package fr.drjeanjean.ragmuffin.llmconfig;

import fr.drjeanjean.ragmuffin.llmconfig.dto.LlmConfigMapper;
import fr.drjeanjean.ragmuffin.llmconfig.dto.LlmConfigResponse;
import fr.drjeanjean.ragmuffin.llmconfig.dto.UpdateLlmConfigRequest;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(value = "/api/workspaces/{workspaceId}/llm-config", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class LlmConfigController {

    private final LlmConfigService llmConfigService;

    @GetMapping
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER')")
    @Operation(operationId = "getLlmConfig")
    public LlmConfigResponse getLlmConfig(@PathVariable UUID workspaceId) {
        var llmConfig = llmConfigService.get(workspaceId);
        return LlmConfigMapper.INSTANCE.toResponse(llmConfig);
    }

    @PutMapping
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER')")
    @Operation(operationId = "updateLlmConfig")
    public LlmConfigResponse updateLlmConfig(@PathVariable UUID workspaceId,
                                             @Valid @RequestBody UpdateLlmConfigRequest request) {
        var llmConfig = llmConfigService.update(workspaceId, request);
        return LlmConfigMapper.INSTANCE.toResponse(llmConfig);
    }
}
