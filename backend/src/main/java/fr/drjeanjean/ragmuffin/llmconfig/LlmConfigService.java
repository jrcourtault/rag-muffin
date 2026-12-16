package fr.drjeanjean.ragmuffin.llmconfig;

import fr.drjeanjean.ragmuffin.llmconfig.dto.UpdateLlmConfigRequest;
import fr.drjeanjean.ragmuffin.llmconfig.properties.LlmUrlProperties;
import fr.drjeanjean.ragmuffin.workspace.WorkspaceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Slf4j
@Service
@Transactional(rollbackFor = Exception.class)
@RequiredArgsConstructor
public class LlmConfigService {

    private final WorkspaceService workspaceService;
    private final LlmUrlProperties llmUrlProperties;

    public LlmConfig get(UUID workspaceId) {
        return workspaceService.findById(workspaceId).getLlmConfig();
    }

    public LlmConfig update(UUID workspaceId, UpdateLlmConfigRequest request) {
        var workspace = workspaceService.findById(workspaceId);
        if (!request.baseUrl().matches(llmUrlProperties.allowedPattern())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "LLM base URL not allowed.");
        }
        workspace.updateLlmConfig(request.baseUrl(), request.apiKey(), request.model());
        log.info("Updated LLM config for workspace {}", workspace.getId());
        return workspace.getLlmConfig();
    }
}
