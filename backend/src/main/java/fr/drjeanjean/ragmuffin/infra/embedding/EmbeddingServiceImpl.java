package fr.drjeanjean.ragmuffin.infra.embedding;

import fr.drjeanjean.ragmuffin.infra.embedding.dto.DenseEmbedding;
import fr.drjeanjean.ragmuffin.infra.embedding.dto.Embedding;
import fr.drjeanjean.ragmuffin.infra.embedding.dto.SparseEmbedding;
import fr.drjeanjean.ragmuffin.infra.embedding.properties.EmbeddingProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.client.JdkClientHttpRequestFactory;

@Slf4j
@Service
@Profile("!test")
public class EmbeddingServiceImpl implements EmbeddingService {

    private static final int MAX_BATCH_SIZE = 32;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private final RestClient client;

    public EmbeddingServiceImpl(EmbeddingProperties properties) {
        // HTTP/1.1 forcé : le HttpClient JDK envoie par défaut un Upgrade h2c
        // que les serveurs ASGI (uvicorn, hypercorn) ne gèrent pas correctement
        var httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());
        this.client = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public Embedding embed(String text) {
        return embedBatch(List.of(text)).getFirst();
    }

    @Override
    public List<Embedding> embedBatch(List<String> texts) {
        if (texts.size() <= MAX_BATCH_SIZE) {
            return doEmbed(texts);
        }

        log.debug("Splitting {} texts into batches of {}", texts.size(), MAX_BATCH_SIZE);
        var result = new ArrayList<Embedding>(texts.size());
        for (int i = 0; i < texts.size(); i += MAX_BATCH_SIZE) {
            var batch = texts.subList(i, Math.min(i + MAX_BATCH_SIZE, texts.size()));
            result.addAll(doEmbed(batch));
        }
        return result;
    }

    private List<Embedding> doEmbed(List<String> texts) {
        log.debug("Embedding request: texts={}", texts.size());

        var response = client.post()
                .uri("/embed")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new EmbedRequest(texts))
                .retrieve()
                .body(new ParameterizedTypeReference<List<EmbedResult>>() {});

        log.debug("Embedding response: {} dense + sparse vectors", response.size());

        return response.stream()
                .map(r -> new Embedding(new DenseEmbedding(r.dense()), toSparseEmbedding(r.sparse())))
                .toList();
    }

    private static SparseEmbedding toSparseEmbedding(List<SparseEntry> entries) {
        var indices = new ArrayList<Integer>(entries.size());
        var values = new ArrayList<Float>(entries.size());
        for (var entry : entries) {
            indices.add(entry.index());
            values.add(entry.value());
        }
        return new SparseEmbedding(indices, values);
    }

    // ── Request/Response records (format serveur BGE-M3) ──

    record EmbedRequest(List<String> inputs) {}

    record EmbedResult(float[] dense, List<SparseEntry> sparse) {}

    record SparseEntry(int index, float value) {}
}
