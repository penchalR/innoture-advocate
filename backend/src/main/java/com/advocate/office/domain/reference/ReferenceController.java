package com.advocate.office.domain.reference;

import com.advocate.office.common.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reference")
public class ReferenceController {

    public record CourtView(UUID id, String name, String location) {}
    public record NameView(UUID id, String name) {}
    public record AdvocateView(UUID id, String fullName) {}
    public record ReferenceResponse(List<NameView> caseTypes, List<CourtView> courts,
                                    List<NameView> stages, List<NameView> purposes,
                                    List<AdvocateView> advocates) {}
    public record CreateCourtRequest(@NotBlank String name, String location) {}
    public record CreateNameRequest(@NotBlank String name) {}

    private final ReferenceService referenceService;
    private final AuthContext authContext;

    public ReferenceController(ReferenceService referenceService, AuthContext authContext) {
        this.referenceService = referenceService;
        this.authContext = authContext;
    }

    @GetMapping
    public ReferenceResponse reference() {
        UUID officeId = authContext.currentUser().officeId();
        ReferenceService.ReferenceBundle bundle = referenceService.bundle(officeId);
        return new ReferenceResponse(
                bundle.caseTypes().stream().map(t -> new NameView(t.getId(), t.getName())).toList(),
                bundle.courts().stream().map(c -> new CourtView(c.getId(), c.getName(), c.getLocation())).toList(),
                bundle.stages().stream().map(s -> new NameView(s.getId(), s.getName())).toList(),
                bundle.purposes().stream().map(p -> new NameView(p.getId(), p.getName())).toList(),
                bundle.advocates().stream().map(a -> new AdvocateView(a.getId(), a.getFullName())).toList());
    }

    @PostMapping("/courts")
    @PreAuthorize("hasRole('ADMIN')")
    public CourtView createCourt(@Valid @RequestBody CreateCourtRequest request) {
        var cu = authContext.currentUser();
        return view(referenceService.createCourt(cu.officeId(), request.name(), request.location(), cu.id()));
    }

    @PostMapping("/case-types")
    @PreAuthorize("hasRole('ADMIN')")
    public NameView createCaseType(@Valid @RequestBody CreateNameRequest request) {
        var cu = authContext.currentUser();
        return view(referenceService.createCaseType(cu.officeId(), request.name(), cu.id()));
    }

    @PostMapping("/stages")
    @PreAuthorize("hasRole('ADMIN')")
    public NameView createStage(@Valid @RequestBody CreateNameRequest request) {
        var cu = authContext.currentUser();
        return view(referenceService.createStage(cu.officeId(), request.name(), 0, cu.id()));
    }

    @PostMapping("/purposes")
    @PreAuthorize("hasRole('ADMIN')")
    public NameView createPurpose(@Valid @RequestBody CreateNameRequest request) {
        var cu = authContext.currentUser();
        return view(referenceService.createPurpose(cu.officeId(), request.name(), cu.id()));
    }

    private static CourtView view(Court c) {
        return new CourtView(c.getId(), c.getName(), c.getLocation());
    }

    private static NameView view(ReferenceEntity e) {
        return new NameView(e.getId(), e.getName());
    }
}
