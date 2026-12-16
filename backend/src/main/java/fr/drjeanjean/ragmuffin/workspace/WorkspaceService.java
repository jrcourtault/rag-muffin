package fr.drjeanjean.ragmuffin.workspace;

import fr.drjeanjean.ragmuffin.document.DocumentService;
import fr.drjeanjean.ragmuffin.llmconfig.properties.DefaultLlmConfigProperties;
import fr.drjeanjean.ragmuffin.user.UserService;
import fr.drjeanjean.ragmuffin.vertical.VerticalService;
import fr.drjeanjean.ragmuffin.workspace.dto.WorkspaceMapper;
import fr.drjeanjean.ragmuffin.workspace.dto.multi.CreateWorkspaceWithOwnerRequest;
import fr.drjeanjean.ragmuffin.workspace.dto.multi.UpdateWorkspaceWithOwnerRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@Transactional(rollbackFor = Exception.class)
@RequiredArgsConstructor
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final VerticalService verticalService;
    private final UserService userService;
    private final DocumentService documentService;
    private final DefaultLlmConfigProperties defaultLlmConfigProperties;

    public Workspace create(CreateWorkspaceWithOwnerRequest request) {
        var vertical = verticalService.findById(request.createWorkspaceRequest().verticalId());
        var workspace = workspaceRepository.save(
                WorkspaceMapper.INSTANCE.toEntity(request.createWorkspaceRequest(), vertical, defaultLlmConfigProperties));
        userService.createOwner(workspace.getId(), request.createOwnerRequest());
        log.info("Created workspace {} ({})", workspace.getId(), workspace.getName());
        return workspace;
    }

    public Page<Workspace> getPage(Specification<Workspace> spec, Pageable pageable) {
        return workspaceRepository.findAll(spec, pageable);
    }

    public Workspace findById(UUID id) {
        return workspaceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public Workspace findByIdWithVertical(UUID id) {
        return workspaceRepository.findByIdWithVertical(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public Workspace update(UUID id, UpdateWorkspaceWithOwnerRequest request) {
        var workspace = findById(id);
        var r = request.updateWorkspaceRequest();
        var vertical = verticalService.findById(r.verticalId());
        workspace.update(r.name(), vertical, r.active(),
                r.prefetchSize(), r.rerank(), r.topK());
        userService.updateOwner(workspace.getId(), request.updateOwnerRequest());
        log.info("Updated workspace {} ({})", workspace.getId(), workspace.getName());
        return workspace;
    }

    public void delete(UUID id) {
        var workspace = findById(id);
        if (workspace.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot delete an active workspace");
        }
        documentService.deleteAllByWorkspaceId(workspace.getId());
        workspaceRepository.delete(workspace);
        log.info("Deleted workspace {} ({})", workspace.getId(), workspace.getName());
    }

    public List<Workspace> findActiveWorkspacesByUserIdpId(UUID idpId) {
        return workspaceRepository.findActiveByUserIdpId(idpId);
    }
}
