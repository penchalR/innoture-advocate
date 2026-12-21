package com.advocate.office.domain.auth;

import com.advocate.office.common.AuthContext;
import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record UserView(UUID id, String fullName, String email, String role, boolean active, WebAccess.Status webAccess) {}
    public record LoginResponse(String token, UserView user) {}
    public record CreateUserRequest(@NotBlank String fullName, @NotBlank @Email String email,
                                     @NotBlank String password, @NotBlank String role) {}
    public record PatchUserRequest(Boolean active, String role) {}

    private final AuthService authService;
    private final AuthContext authContext;

    private final WebAccess webAccess;

    public AuthController(AuthService authService, AuthContext authContext, WebAccess webAccess) {
        this.webAccess = webAccess;
        this.authService = authService;
        this.authContext = authContext;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        AuthService.LoginResult result = authService.login(request.email(), request.password());
        UserView view = new UserView(result.id(), result.fullName(), result.email(), result.role(), true, null);
        return new LoginResponse(result.token(), view);
    }

    @GetMapping("/me")
    public UserView me() {
        CurrentUser cu = authContext.currentUser();
        return authService.officeUsers(cu.officeId()).stream()
                .filter(u -> u.getId().equals(cu.id()))
                .findFirst()
                .map(u -> view(u, null))
                .orElse(new UserView(cu.id(), cu.email(), cu.email(), cu.role(), true, null));
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserView> users() {
        List<User> users = authService.officeUsers(authContext.currentUser().officeId());
        var status = webAccess.snapshot(users);
        return users.stream().map(u -> view(u, status.apply(u))).toList();
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public UserView create(@Valid @RequestBody CreateUserRequest request) {
        User created = authService.createUser(authContext.currentUser().officeId(),
                request.fullName(), request.email(), request.password(), request.role());
        return view(created, webAccess.sync(created));
    }

    @PatchMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserView patch(@PathVariable UUID id, @RequestBody PatchUserRequest request) {
        CurrentUser actor = authContext.currentUser();
        if (actor.id().equals(id) && Boolean.FALSE.equals(request.active())) {
            throw ApiException.badRequest("You cannot deactivate your own account");
        }
        User updated = authService.patchUser(actor.officeId(), id, request.active(), request.role());
        return view(updated, request.active() == null ? null : webAccess.sync(updated));
    }

    @PostMapping("/users/{id}/web-access")
    @PreAuthorize("hasRole('ADMIN')")
    public UserView sync(@PathVariable UUID id) {
        User user = authService.officeUser(authContext.currentUser().officeId(), id);
        return view(user, webAccess.sync(user));
    }

    private static UserView view(User u, WebAccess.Status access) {
        return new UserView(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), Boolean.TRUE.equals(u.getActive()), access);
    }
}
