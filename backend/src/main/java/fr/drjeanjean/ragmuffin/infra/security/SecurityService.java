package fr.drjeanjean.ragmuffin.infra.security;

import fr.drjeanjean.ragmuffin.document.DocumentService;
import fr.drjeanjean.ragmuffin.infra.idp.IdpRole;
import fr.drjeanjean.ragmuffin.user.UserRole;
import fr.drjeanjean.ragmuffin.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SecurityService {

    private final JwtService jwtService;
    private final UserService userService;
    private final DocumentService documentService;

    public UUID getIdpId() {
        return jwtService.getIdpId();
    }

    public boolean isAdmin() {
        return jwtService.hasIdpRole(IdpRole.ADMIN);
    }

    public boolean workspaceIsEnabledAndHasRole(UUID workspaceId, String... allowedRoles) {
        var user = userService.findOptionalByIdpIdAndWorkspaceId(getIdpId(), workspaceId);
        if (user.isEmpty()) {
            return false;
        }
        var roles = Arrays.stream(allowedRoles).map(UserRole::valueOf).toList();
        return roles.contains(user.get().getRole());
    }

    public boolean targetUserIsNotOwner(UUID userId) {
        return userService.findOptionalById(userId)
                .map(user -> user.getRole() != UserRole.OWNER)
                .orElse(false);
    }

    public boolean documentBelongsToWorkspace(UUID documentId, UUID workspaceId) {
        return documentService.findOptionalById(documentId)
                .map(document -> document.getWorkspace().getId().equals(workspaceId))
                .orElse(false);
    }

    public boolean userBelongsToWorkspace(UUID userId, UUID workspaceId) {
        return userService.findOptionalById(userId)
                .map(user -> user.getWorkspace().getId().equals(workspaceId))
                .orElse(false);
    }

}
