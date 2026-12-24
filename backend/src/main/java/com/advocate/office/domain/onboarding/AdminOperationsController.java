package com.advocate.office.domain.onboarding;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.AuthContext;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.document.DocumentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Platform-operator-only operational diagnostics (counts only, zero tenant data or storage keys).
 */
@RestController
@RequestMapping("/api/v1/admin/operations")
public class AdminOperationsController {

    private final AuthContext authContext;
    private final UserRepository users;
    private final DocumentService documents;

    public AdminOperationsController(AuthContext authContext, UserRepository users, DocumentService documents) {
        this.authContext = authContext;
        this.users = users;
        this.documents = documents;
    }

    @GetMapping("/storage-cleanups")
    public DocumentService.StorageCleanupCounts storageCleanups() {
        CurrentUser actor = authContext.currentUser();
        var user = users.findByOfficeIdAndId(actor.officeId(), actor.id())
                .orElseThrow(() -> ApiException.forbidden("Platform administrator access required"));
        if (!Boolean.TRUE.equals(user.getPlatformAdmin()) || !Boolean.TRUE.equals(user.getActive())) {
            throw ApiException.forbidden("Platform administrator access required");
        }
        return documents.storageCleanupCounts();
    }
}
