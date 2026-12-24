package com.advocate.office.domain.workspace;

import com.advocate.office.common.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DraftAndSummaryController {

    public record CreateDraftRequest(
            UUID caseId,
            UUID templateId,
            @NotBlank String docType,
            String language,
            @NotBlank String title,
            List<DraftAndSummaryService.SectionItem> sections,
            List<SourceRefValidator.SourceRef> sourceRefs,
            List<String> missingInfo,
            String reviewNotes) {}

    public record UpdateDraftRequest(
            @NotNull Integer expectedVersionLock,
            String title,
            List<DraftAndSummaryService.SectionItem> sections,
            List<SourceRefValidator.SourceRef> sourceRefs,
            List<String> missingInfo,
            String reviewNotes) {}

    public record UpdateSectionRequest(
            @NotNull Integer expectedVersionLock,
            @NotNull String content,
            String reviewNotes) {}

    public record ApproveRequest(@NotNull Integer expectedVersionLock) {}

    public record CreateSummaryRequest(
            UUID caseId,
            @NotBlank String summaryType,
            String language,
            @NotBlank String title,
            Map<String, Object> content,
            List<SourceRefValidator.SourceRef> sourceRefs,
            Map<String, Object> coverage,
            List<String> warnings) {}

    public record UpdateSummaryRequest(
            @NotNull Integer expectedVersionLock,
            Map<String, Object> content,
            List<SourceRefValidator.SourceRef> sourceRefs,
            Map<String, Object> coverage,
            List<String> warnings) {}

    private final DraftAndSummaryService service;
    private final AuthContext authContext;

    public DraftAndSummaryController(DraftAndSummaryService service, AuthContext authContext) {
        this.service = service;
        this.authContext = authContext;
    }

    @GetMapping("/templates")
    public List<DraftAndSummaryService.TemplateView> templates(
            @RequestParam(required = false) String docType,
            @RequestParam(required = false) String language) {
        return service.templates(authContext.currentUser().officeId(), docType, language);
    }

    @GetMapping("/drafts")
    public List<DraftAndSummaryService.DraftView> listDrafts(@RequestParam(required = false) UUID caseId) {
        return service.listDrafts(authContext.currentUser(), caseId);
    }

    @PostMapping("/drafts")
    public DraftAndSummaryService.DraftView createDraft(@Valid @RequestBody CreateDraftRequest r) {
        return service.createDraft(authContext.currentUser(), r.caseId(), r.templateId(), r.docType(),
                r.language(), r.title(), r.sections(), r.sourceRefs(), r.missingInfo(), r.reviewNotes());
    }

    @GetMapping("/drafts/{id}")
    public DraftAndSummaryService.DraftView getDraft(@PathVariable UUID id) {
        return service.getDraft(authContext.currentUser(), id);
    }

    @GetMapping("/drafts/{id}/versions")
    public List<DraftAndSummaryService.DraftVersionView> draftVersions(@PathVariable UUID id) {
        return service.draftVersions(authContext.currentUser(), id);
    }

    @GetMapping("/drafts/{id}/approvals")
    public List<DraftAndSummaryService.ApprovalHistoryRow> draftApprovals(@PathVariable UUID id) {
        return service.draftApprovals(authContext.currentUser(), id);
    }

    @GetMapping("/drafts/{id}/export")
    public ResponseEntity<byte[]> exportDraft(@PathVariable UUID id,
                                              @RequestParam(defaultValue = "txt") String format) {
        var exported = service.exportDraft(authContext.currentUser(), id, format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + exported.fileName() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(exported.contentType()))
                .body(exported.bytes());
    }

    @PutMapping("/drafts/{id}")
    public DraftAndSummaryService.DraftView updateDraft(
            @PathVariable UUID id, @Valid @RequestBody UpdateDraftRequest r) {
        return service.updateDraft(authContext.currentUser(), id, r.expectedVersionLock(), r.title(),
                r.sections(), r.sourceRefs(), r.missingInfo(), r.reviewNotes());
    }

    @PatchMapping("/drafts/{id}/sections/{sectionKey}")
    public DraftAndSummaryService.DraftView updateSection(
            @PathVariable UUID id, @PathVariable String sectionKey,
            @Valid @RequestBody UpdateSectionRequest r) {
        return service.updateDraftSection(authContext.currentUser(), id, sectionKey,
                r.expectedVersionLock(), r.content(), r.reviewNotes());
    }

    @PostMapping("/drafts/{id}/approve")
    public DraftAndSummaryService.DraftView approveDraft(
            @PathVariable UUID id, @Valid @RequestBody ApproveRequest r) {
        return service.approveDraft(authContext.currentUser(), id, r.expectedVersionLock());
    }

    @GetMapping("/summaries")
    public List<DraftAndSummaryService.SummaryView> listSummaries(@RequestParam(required = false) UUID caseId) {
        return service.listSummaries(authContext.currentUser(), caseId);
    }

    @PostMapping("/summaries")
    public DraftAndSummaryService.SummaryView createSummary(@Valid @RequestBody CreateSummaryRequest r) {
        return service.createSummary(authContext.currentUser(), r.caseId(), r.summaryType(), r.language(),
                r.title(), r.content(), r.sourceRefs(), r.coverage(), r.warnings());
    }

    @GetMapping("/summaries/{id}")
    public DraftAndSummaryService.SummaryView getSummary(@PathVariable UUID id) {
        return service.getSummary(authContext.currentUser(), id);
    }

    @GetMapping("/summaries/{id}/approvals")
    public List<DraftAndSummaryService.ApprovalHistoryRow> summaryApprovals(@PathVariable UUID id) {
        return service.summaryApprovals(authContext.currentUser(), id);
    }

    @GetMapping("/summaries/{id}/export")
    public ResponseEntity<byte[]> exportSummary(@PathVariable UUID id,
                                                @RequestParam(defaultValue = "txt") String format) {
        var exported = service.exportSummary(authContext.currentUser(), id, format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + exported.fileName() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(exported.contentType()))
                .body(exported.bytes());
    }

    @PutMapping("/summaries/{id}")
    public DraftAndSummaryService.SummaryView updateSummary(
            @PathVariable UUID id, @Valid @RequestBody UpdateSummaryRequest r) {
        return service.updateSummary(authContext.currentUser(), id, r.expectedVersionLock(),
                r.content(), r.sourceRefs(), r.coverage(), r.warnings());
    }

    @PostMapping("/summaries/{id}/approve")
    public DraftAndSummaryService.SummaryView approveSummary(
            @PathVariable UUID id, @Valid @RequestBody ApproveRequest r) {
        return service.approveSummary(authContext.currentUser(), id, r.expectedVersionLock());
    }
}
