package com.advocate.office.domain.client;

import com.advocate.office.common.AuthContext;
import com.advocate.office.domain.casemgmt.CaseRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {

    public record ClientView(UUID id, String fullName, String mobile, String email, String address, String notes) {}
    public record CreateClientRequest(@NotBlank String fullName, String mobile, String email,
                                      String address, String notes) {}
    public record ClientCaseView(UUID id, String internalRef, String caseNumber, String title, String status) {}
    public record ClientDetailView(ClientView client, List<ClientCaseView> cases) {}

    private final ClientService clientService;
    private final CaseRepository caseRepository;
    private final AuthContext authContext;

    public ClientController(ClientService clientService, CaseRepository caseRepository, AuthContext authContext) {
        this.clientService = clientService;
        this.caseRepository = caseRepository;
        this.authContext = authContext;
    }

    @GetMapping
    public List<ClientView> list(@RequestParam(required = false) String q,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "50") int size) {
        UUID officeId = authContext.currentUser().officeId();
        return clientService.search(officeId, q, page, size).stream().map(ClientController::view).toList();
    }

    @PostMapping
    public ClientView create(@Valid @RequestBody CreateClientRequest request) {
        var cu = authContext.currentUser();
        return view(clientService.create(cu.officeId(), request.fullName(), request.mobile(), request.email(),
                request.address(), request.notes(), cu.id()));
    }

    @GetMapping("/{id}")
    public ClientDetailView detail(@PathVariable UUID id) {
        var cu = authContext.currentUser();
        Client client = clientService.get(cu.officeId(), id);
        List<ClientCaseView> cases = caseRepository.findByOfficeIdAndClientIdAndArchivedFalse(cu.officeId(), id)
                .stream()
                .filter(c -> !"ADVOCATE".equals(cu.role()) || cu.id().equals(c.getAssignedAdvocateId()))
                .map(c -> new ClientCaseView(c.getId(), c.getInternalRef(), c.getCaseNumber(), c.getTitle(), c.getStatus()))
                .toList();
        return new ClientDetailView(view(client), cases);
    }

    @PutMapping("/{id}")
    public ClientView update(@PathVariable UUID id, @Valid @RequestBody CreateClientRequest request) {
        var cu = authContext.currentUser();
        return view(clientService.update(cu.officeId(), id, request.fullName(), request.mobile(), request.email(),
                request.address(), request.notes(), cu.id()));
    }

    private static ClientView view(Client c) {
        return new ClientView(c.getId(), c.getFullName(), c.getMobile(), c.getEmail(), c.getAddress(), c.getNotes());
    }
}
