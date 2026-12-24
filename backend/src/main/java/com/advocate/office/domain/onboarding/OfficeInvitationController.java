package com.advocate.office.domain.onboarding;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.AuthContext;
import com.advocate.office.domain.auth.LoginRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class OfficeInvitationController {

    public record CreateInvitationRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 200) String fullName,
            @NotBlank String role) {}

    public record AcceptInvitationRequest(
            @NotBlank @Size(max = 200) String token,
            @NotBlank @Size(min = 8, max = 128) String password) {}

    private final OfficeInvitationService service;
    private final AuthContext authContext;
    private final LoginRateLimiter rateLimiter;

    public OfficeInvitationController(OfficeInvitationService service, AuthContext authContext,
                                      LoginRateLimiter rateLimiter) {
        this.service = service;
        this.authContext = authContext;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/admin/invitations")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public OfficeInvitationService.InvitationView create(@Valid @RequestBody CreateInvitationRequest request) {
        return service.create(authContext.currentUser(), request.email(), request.fullName(), request.role());
    }

    @GetMapping("/admin/invitations")
    @PreAuthorize("hasRole('ADMIN')")
    public List<OfficeInvitationService.InvitationView> list() {
        return service.list(authContext.currentUser());
    }

    @PostMapping("/admin/invitations/{id}/revoke")
    @PreAuthorize("hasRole('ADMIN')")
    public OfficeInvitationService.InvitationView revoke(@PathVariable UUID id) {
        return service.revoke(authContext.currentUser(), id);
    }

    @PostMapping("/admin/invitations/{id}/resend")
    @PreAuthorize("hasRole('ADMIN')")
    public OfficeInvitationService.InvitationView resend(@PathVariable UUID id) {
        return service.resend(authContext.currentUser(), id);
    }

    @PostMapping("/public/invitations/accept")
    @ResponseStatus(HttpStatus.CREATED)
    public OfficeInvitationService.AcceptedUserView accept(
            @Valid @RequestBody AcceptInvitationRequest request, HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        String bucket = "invite-accept";
        rateLimiter.checkAllowed(bucket, ip);
        try {
            OfficeInvitationService.AcceptedUserView created = service.accept(request.token(), request.password());
            rateLimiter.clear(bucket, ip);
            return created;
        } catch (ApiException ex) {
            if (ex.status().value() == 400 || ex.status().value() == 404 || ex.status().value() == 410) {
                rateLimiter.recordFailure(bucket, ip);
            }
            throw ex;
        }
    }
}
