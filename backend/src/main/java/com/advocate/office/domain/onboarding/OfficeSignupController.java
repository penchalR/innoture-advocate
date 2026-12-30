package com.advocate.office.domain.onboarding;

import com.advocate.office.common.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class OfficeSignupController {

    public record SubmitRequest(
            @NotBlank @Size(max = 200) String officeName,
            @NotBlank @Size(max = 200) String contactName,
            @NotBlank @Email @Size(max = 200) String contactEmail,
            @Size(max = 30) String phone,
            @Size(max = 100) String state,
            @Size(max = 1000) String notes) {}

    public record SubmitResponse(UUID id, String status, LocalDateTime createdAt) {}

    public record ReviewRequest(
            @NotBlank String decision,
            @Size(max = 500) String reason) {}

    public record SignupRequestView(UUID id, String officeName, String contactName, String contactEmail,
                                    String phone, String state, String notes, String status,
                                    UUID reviewedBy, LocalDateTime reviewedAt, String rejectionReason,
                                    LocalDateTime createdAt, UUID provisionedOfficeId,
                                    OfficeInvitationService.InvitationView initialInvitation) {}

    private final OfficeSignupService service;
    private final AuthContext authContext;

    public OfficeSignupController(OfficeSignupService service, AuthContext authContext) {
        this.service = service;
        this.authContext = authContext;
    }

    @PostMapping("/public/signup-requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SubmitResponse submit(@Valid @RequestBody SubmitRequest request) {
        OfficeSignupRequest saved = service.submit(new OfficeSignupService.SubmitCommand(
                request.officeName(), request.contactName(), request.contactEmail(),
                request.phone(), request.state(), request.notes()));
        return new SubmitResponse(saved.getId(), saved.getStatus(), saved.getCreatedAt());
    }

    @GetMapping("/admin/signup-requests")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SignupRequestView> list(@RequestParam(required = false) String status) {
        return service.list(authContext.currentUser(), status).stream()
                .map(request -> {
                    var invitation = service.initialInvitation(request.getId());
                    return view(request, invitation == null ? null : invitation.officeId(), invitation);
                }).toList();
    }

    @PostMapping("/admin/signup-requests/{id}/resend-invitation")
    @PreAuthorize("hasRole('ADMIN')")
    public OfficeInvitationService.InvitationView resend(@PathVariable UUID id) {
        return service.resendInitialInvitation(authContext.currentUser(), id);
    }

    @PostMapping("/admin/signup-requests/{id}/review")
    @PreAuthorize("hasRole('ADMIN')")
    public SignupRequestView review(@PathVariable UUID id, @Valid @RequestBody ReviewRequest request) {
        var outcome = service.reviewWithProvisioning(
                authContext.currentUser(), id, request.decision(), request.reason());
        return view(outcome.request(), outcome.provisionedOfficeId(), outcome.initialInvitation());
    }

    private static SignupRequestView view(OfficeSignupRequest r) {
        return view(r, null, null);
    }

    private static SignupRequestView view(OfficeSignupRequest r, UUID provisionedOfficeId,
                                          OfficeInvitationService.InvitationView initialInvitation) {
        return new SignupRequestView(r.getId(), r.getOfficeName(), r.getContactName(), r.getContactEmail(),
                r.getPhone(), r.getState(), r.getNotes(), r.getStatus(),
                r.getReviewedBy(), r.getReviewedAt(), r.getRejectionReason(), r.getCreatedAt(),
                provisionedOfficeId, initialInvitation);
    }
}
