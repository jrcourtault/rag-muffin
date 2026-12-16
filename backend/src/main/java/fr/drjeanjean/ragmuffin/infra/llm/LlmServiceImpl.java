package fr.drjeanjean.ragmuffin.infra.llm;

import fr.drjeanjean.ragmuffin.infra.llm.dto.LlmConfigDto;
import fr.drjeanjean.ragmuffin.infra.llm.dto.Message;
import fr.drjeanjean.ragmuffin.infra.llm.properties.LlmProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Slf4j
@Service
@Profile("!test")
public class LlmServiceImpl implements LlmService {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private final JdkClientHttpRequestFactory requestFactory;

    public LlmServiceImpl(LlmProperties properties) {
        var httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        this.requestFactory = new JdkClientHttpRequestFactory(httpClient);
        this.requestFactory.setReadTimeout(properties.timeout());
    }

    @Override
    public String chat(List<Message> messages, LlmConfigDto llmConfigDto) {
        var restClient = RestClient.builder()
                .baseUrl(llmConfigDto.baseUrl())
                .requestFactory(requestFactory)
                .defaultHeader("Authorization", "Bearer " + llmConfigDto.apiKey())
                .build();

        var request = new ChatCompletionRequest(llmConfigDto.model(),
                messages.stream()
                        .map(m -> new ChatCompletionRequest.Message(m.role(), m.content()))
                        .toList()
        );

        log.debug("LLM request: model={}, messages={}", llmConfigDto.model(), messages.size());

        try {
            var response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ChatCompletionResponse.class);

            if (response == null || response.choices() == null || response.choices().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from LLM service.");
            }
            var answer = response.choices().getFirst().message().content();
            log.debug("LLM response length={}", answer.length());
            return answer;
        } catch (RestClientResponseException e) {
            var body = e.getResponseBodyAsString();
            if (body.contains("exceed_context_size_error")) {
                log.warn("LLM context size exceeded: {}", body);
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Context exceeds LLM capacity. Reduce the number of documents or chunk size.");
            }
            log.error("LLM error {}: {}", e.getStatusCode(), body);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "LLM service error.");
        } catch (ResourceAccessException e) {
            log.error("LLM unreachable or too slow: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "LLM service error.");
        }
    }

    record ChatCompletionRequest(String model, List<Message> messages) {
        record Message(String role, String content) {}
    }

    record ChatCompletionResponse(List<Choice> choices) {
        record Choice(Message message) {}
        record Message(String role, String content) {}
    }
}
