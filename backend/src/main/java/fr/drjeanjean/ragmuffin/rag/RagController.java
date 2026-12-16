package fr.drjeanjean.ragmuffin.rag;

import fr.drjeanjean.ragmuffin.rag.dto.AskRequest;
import fr.drjeanjean.ragmuffin.rag.dto.AskResponse;
import fr.drjeanjean.ragmuffin.rag.dto.SearchRequest;
import fr.drjeanjean.ragmuffin.rag.dto.SearchResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(value = "/api/workspaces/{workspaceId}/rag", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;

    @PostMapping("/ask")
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER', 'EDITOR', 'VIEWER')")
    @Operation(operationId = "askQuestion")
    public AskResponse ask(@PathVariable UUID workspaceId, @Valid @RequestBody AskRequest request) {
        return ragService.ask(request.question(), workspaceId, request.queryRewriting());
    }

    @PostMapping("/search")
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER', 'EDITOR', 'VIEWER')")
    @Operation(operationId = "searchDocuments")
    public SearchResponse search(@PathVariable UUID workspaceId, @Valid @RequestBody SearchRequest request) {
        return ragService.search(request.question(), workspaceId, request.queryRewriting());
    }
}
