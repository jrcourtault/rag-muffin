package fr.drjeanjean.ragmuffin.user;

import fr.drjeanjean.ragmuffin.infra.security.SecurityService;
import fr.drjeanjean.ragmuffin.user.dto.CreateUserRequest;
import fr.drjeanjean.ragmuffin.user.dto.UpdateUserRequest;
import fr.drjeanjean.ragmuffin.user.dto.UserMapper;
import fr.drjeanjean.ragmuffin.user.dto.UserResponse;
import fr.drjeanjean.ragmuffin.user.specification.UserSpecification;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(value = "/api/workspaces/{workspaceId}/users", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final SecurityService securityService;

    @GetMapping("/me")
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER', 'EDITOR', 'VIEWER')")
    @Operation(operationId = "getMe")
    public UserResponse getMe(@PathVariable UUID workspaceId) {
        var user = userService.findByIdpIdAndWorkspaceId(securityService.getIdpId(), workspaceId);
        return UserMapper.INSTANCE.toResponse(user);
    }

    @PostMapping
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER')")
    @Operation(operationId = "createUser")
    public UserResponse createUser(@PathVariable UUID workspaceId,
                                   @Valid @RequestBody CreateUserRequest request) {
        var user = userService.create(workspaceId, request);
        return UserMapper.INSTANCE.toResponse(user);
    }

    @GetMapping
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER')")
    @Operation(operationId = "listUsers")
    public Page<UserResponse> listUsers(@PathVariable UUID workspaceId,
                                        @RequestParam(required = false) String email,
                                        @RequestParam(required = false) UserRole role,
                                        @RequestParam(required = false) String name,
                                        @ParameterObject Pageable pageable) {
        var spec = UserSpecification.withFilters(workspaceId, email, role, name);
        return userService.getPage(spec, pageable)
                .map(UserMapper.INSTANCE::toResponse);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER')"
            + " and @securityService.userBelongsToWorkspace(#id, #workspaceId)")
    @Operation(operationId = "getUser")
    public UserResponse getUser(@PathVariable UUID workspaceId, @PathVariable UUID id) {
        var user = userService.findById(id);
        return UserMapper.INSTANCE.toResponse(user);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER')"
            + " and @securityService.userBelongsToWorkspace(#id, #workspaceId)"
            + " and @securityService.targetUserIsNotOwner(#id)")
    @Operation(operationId = "updateUser")
    public UserResponse updateUser(@PathVariable UUID workspaceId, @PathVariable UUID id,
                                   @Valid @RequestBody UpdateUserRequest request) {
        var user = userService.update(id, request);
        return UserMapper.INSTANCE.toResponse(user);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@securityService.workspaceIsEnabledAndHasRole(#workspaceId, 'OWNER')"
            + " and @securityService.userBelongsToWorkspace(#id, #workspaceId)"
            + " and @securityService.targetUserIsNotOwner(#id)")
    @Operation(operationId = "deleteUser")
    public void deleteUser(@PathVariable UUID workspaceId, @PathVariable UUID id) {
        userService.delete(id);
    }
}
