package com.advocate.office.domain.auth;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.AuthContext;
import com.advocate.office.common.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public record LoginRequest(@NotBlank String email, @NotBlank String password, UUID officeId) {}
    public record SelectOfficeRequest(@NotBlank String selectionToken, @NotNull UUID officeId) {}
    public record SwitchOfficeRequest(@NotNull UUID officeId) {}
    public record PasswordResetRequestBody(@NotBlank @Email String email) {}
    public record PasswordResetConfirmBody(@NotBlank String token,
                                           @NotBlank @Size(min = 8, max = 128) String newPassword) {}
    public record UserView(UUID id, UUID officeId, String officeName, String fullName, String email,
                           String role, boolean active, WebAccess.Status webAccess,
                           List<IdentityService.MembershipView> memberships) {
        public UserView(UUID id, String fullName, String email, String role, boolean active,
                        WebAccess.Status webAccess) {
            this(id, null, null, fullName, email, role, active, webAccess, null);
        }
    }
    public record LoginResponse(String token, UserView user,
                                boolean officeSelectionRequired, String selectionToken,
                                List<IdentityService.MembershipView> memberships) {}
    public record CreateUserRequest(@NotBlank String fullName, @NotBlank @Email String email,
                                    @NotBlank String password, @NotBlank String role) {}
    public record PatchUserRequest(Boolean active, String role) {}

    private final AuthService authService;
    private final IdentityService identityService;
    private final AuthContext authContext;
    private final WebAccess webAccess;
    private final LoginRateLimiter rateLimiter;

    public AuthController(AuthService authService, IdentityService identityService,
                          AuthContext authContext, WebAccess webAccess,
                          LoginRateLimiter rateLimiter) {
        this.authService = authService;
        this.identityService = identityService;
        this.authContext = authContext;
        this.webAccess = webAccess;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String clientIp = httpRequest.getRemoteAddr();
        rateLimiter.checkAllowed(request.email(), clientIp);
        try {
            IdentityService.LoginOutcome outcome = identityService.login(
                    request.email(), request.password(), request.officeId());
            rateLimiter.clear(request.email(), clientIp);
            return toLoginResponse(outcome);
        } catch (ApiException ex) {
            if (ex.status().value() == 401) {
                rateLimiter.recordFailure(request.email(), clientIp);
            }
            throw ex;
        }
    }

    @PostMapping("/select-office")
    public LoginResponse selectOffice(@Valid @RequestBody SelectOfficeRequest request) {
        return toLoginResponse(identityService.selectOffice(request.selectionToken(), request.officeId()));
    }

    @PostMapping("/switch-office")
    public LoginResponse switchOffice(@Valid @RequestBody SwitchOfficeRequest request) {
        return toLoginResponse(identityService.switchOffice(authContext.currentUser(), request.officeId()));
    }

    @GetMapping("/memberships")
    public List<IdentityService.MembershipView> memberships() {
        return identityService.myMemberships(authContext.currentUser());
    }

    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public IdentityService.PasswordResetRequestResult requestPasswordReset(
            @Valid @RequestBody PasswordResetRequestBody body, HttpServletRequest httpRequest) {
        rateLimiter.checkAllowed("pwreset:" + body.email(), httpRequest.getRemoteAddr());
        return identityService.requestPasswordReset(body.email());
    }

    @PostMapping("/password-reset/confirm")
    public java.util.Map<String, String> confirmPasswordReset(
            @Valid @RequestBody PasswordResetConfirmBody body, HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        rateLimiter.checkAllowed("pwconfirm", ip);
        try {
            identityService.confirmPasswordReset(body.token(), body.newPassword());
            rateLimiter.clear("pwconfirm", ip);
            return java.util.Map.of("status", "PASSWORD_UPDATED");
        } catch (ApiException ex) {
            rateLimiter.recordFailure("pwconfirm", ip);
            throw ex;
        }
    }

    @GetMapping("/legacy-conflicts")
    @PreAuthorize("hasRole('ADMIN')")
    public List<IdentityService.LegacyConflictView> legacyConflicts() {
        return identityService.legacyConflicts(authContext.currentUser());
    }

    @GetMapping("/me")
    public UserView me() {
        CurrentUser cu = authContext.currentUser();
        List<IdentityService.MembershipView> memberships = identityService.myMemberships(cu);
        String officeName = memberships.stream()
                .filter(m -> cu.officeId().equals(m.officeId()))
                .map(IdentityService.MembershipView::officeName)
                .findFirst().orElse(null);
        return authService.officeUsers(cu.officeId()).stream()
                .filter(u -> u.getId().equals(cu.id()))
                .findFirst()
                .map(u -> new UserView(u.getId(), u.getOfficeId(), officeName, u.getFullName(),
                        u.getEmail(), u.getRole(), Boolean.TRUE.equals(u.getActive()), null, memberships))
                .orElse(new UserView(cu.id(), cu.officeId(), officeName, cu.email(),
                        cu.email(), cu.role(), true, null, memberships));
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
        if (actor.id().equals(id) && request.role() != null && !"ADMIN".equals(request.role())) {
            throw ApiException.badRequest("You cannot remove your own ADMIN role");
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

    private static LoginResponse toLoginResponse(IdentityService.LoginOutcome o) {
        UserView user = o.officeSelectionRequired()
                ? null
                : new UserView(o.id(), o.officeId(), o.officeName(), o.fullName(), o.email(),
                        o.role(), true, null, o.memberships());
        return new LoginResponse(o.token(), user, o.officeSelectionRequired(), o.selectionToken(), o.memberships());
    }

    private static UserView view(User u, WebAccess.Status access) {
        return new UserView(u.getId(), u.getOfficeId(), null, u.getFullName(), u.getEmail(),
                u.getRole(), Boolean.TRUE.equals(u.getActive()), access, null);
    }
}
