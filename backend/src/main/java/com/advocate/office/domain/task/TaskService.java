package com.advocate.office.domain.task;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.BusinessClock;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private static final Set<String> STATUSES = Set.of("OPEN", "IN_PROGRESS", "DONE", "CANCELLED");
    private static final Set<String> PRIORITIES = Set.of("NORMAL", "HIGH", "URGENT");

    private final TaskRepository tasks;
    private final CaseRepository cases;
    private final UserRepository users;
    private final AuditService audit;

    public TaskService(TaskRepository tasks, CaseRepository cases, UserRepository users, AuditService audit) {
        this.tasks = tasks;
        this.cases = cases;
        this.users = users;
        this.audit = audit;
    }

    public List<Task> list(CurrentUser actor, String status, boolean overdueOnly, UUID caseId) {
        if (caseId != null) {
            requireCaseAccess(actor, caseId);
        }
        List<Task> base;
        if (overdueOnly) {
            base = tasks.findByOfficeIdAndStatusInAndDueDateLessThanOrderByDueDateAsc(
                    actor.officeId(), List.of("OPEN", "IN_PROGRESS"), BusinessClock.today());
        } else if (status != null && !status.isBlank()) {
            base = tasks.findByOfficeIdAndStatusOrderByDueDateAsc(actor.officeId(), status);
        } else {
            base = caseId == null
                    ? tasks.findByOfficeIdOrderByDueDateAsc(actor.officeId())
                    : tasks.findByOfficeIdAndCaseIdOrderByDueDateAsc(actor.officeId(), caseId);
        }
        return base.stream()
                .filter(t -> caseId == null || caseId.equals(t.getCaseId()))
                .filter(t -> status == null || status.isBlank() || status.equals(t.getStatus()))
                .filter(t -> !"ADVOCATE".equals(actor.role())
                        || t.getCaseId() == null
                        || cases.findByOfficeIdAndId(actor.officeId(), t.getCaseId())
                                .map(c -> actor.id().equals(c.getAssignedAdvocateId())).orElse(false))
                .toList();
    }

    @Transactional
    public Task create(CurrentUser actor, UUID caseId, String title, UUID assignedToId, LocalDate dueDate,
                      String priority) {
        if (title == null || title.isBlank()) {
            throw ApiException.badRequest("title is required");
        }
        if (priority != null && !PRIORITIES.contains(priority)) {
            throw ApiException.badRequest("priority must be NORMAL, HIGH or URGENT");
        }
        if (caseId != null) {
            requireCaseAccess(actor, caseId);
        }
        if (assignedToId != null) {
            users.findByOfficeIdAndId(actor.officeId(), assignedToId)
                    .orElseThrow(() -> ApiException.badRequest("Unknown assignee"));
        }
        Task task = new Task();
        task.setId(UUID.randomUUID());
        task.setOfficeId(actor.officeId());
        task.setCaseId(caseId);
        task.setTitle(title.trim());
        task.setAssignedToId(assignedToId);
        task.setDueDate(dueDate);
        task.setPriority(priority == null ? "NORMAL" : priority);
        task.setStatus("OPEN");
        LocalDateTime now = LocalDateTime.now();
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        Task saved = tasks.save(task);
        audit.record(actor.officeId(), "task", saved.getId().toString(), "create", actor.id(),
                java.util.Map.of("title", saved.getTitle()));
        return saved;
    }

    @Transactional
    public Task patch(CurrentUser actor, UUID taskId, String status, String completionRemarks) {
        return update(actor, taskId, status, completionRemarks, null, null, null, null, false, null, false);
    }

    @Transactional
    public Task update(CurrentUser actor, UUID taskId, String status, String completionRemarks,
                       String title, LocalDate dueDate, String priority,
                       UUID assignedToId, boolean updateAssignee,
                       UUID caseId, boolean updateCase) {
        Task task = tasks.findByOfficeIdAndId(actor.officeId(), taskId)
                .orElseThrow(() -> ApiException.notFound("Task not found"));
        if (task.getCaseId() != null) {
            requireCaseAccess(actor, task.getCaseId());
        }
        if (updateCase) {
            if (caseId != null) {
                requireCaseAccess(actor, caseId);
            }
            task.setCaseId(caseId);
        }
        if (title != null) {
            if (title.isBlank()) {
                throw ApiException.badRequest("title cannot be blank");
            }
            task.setTitle(title.trim());
        }
        if (dueDate != null) {
            task.setDueDate(dueDate);
        }
        if (priority != null) {
            if (!PRIORITIES.contains(priority)) {
                throw ApiException.badRequest("priority must be NORMAL, HIGH or URGENT");
            }
            task.setPriority(priority);
        }
        if (updateAssignee) {
            if (assignedToId != null) {
                users.findByOfficeIdAndId(actor.officeId(), assignedToId)
                        .orElseThrow(() -> ApiException.badRequest("Unknown assignee"));
            }
            task.setAssignedToId(assignedToId);
        }
        if (status != null) {
            if (!STATUSES.contains(status)) {
                throw ApiException.badRequest("status must be OPEN, IN_PROGRESS, DONE or CANCELLED");
            }
            task.setStatus(status);
        }
        if (completionRemarks != null) {
            task.setCompletionRemarks(completionRemarks);
        }
        task.setUpdatedAt(LocalDateTime.now());
        Task saved = tasks.save(task);
        audit.record(actor.officeId(), "task", saved.getId().toString(), "update", actor.id(),
                java.util.Map.of("status", saved.getStatus()));
        return saved;
    }

    @Transactional
    public void delete(CurrentUser actor, UUID taskId) {
        Task task = tasks.findByOfficeIdAndId(actor.officeId(), taskId)
                .orElseThrow(() -> ApiException.notFound("Task not found"));
        if (task.getCaseId() != null) {
            requireCaseAccess(actor, task.getCaseId());
        }
        if ("ASSISTANT".equals(actor.role())) {
            throw ApiException.forbidden("Assistants may not delete tasks");
        }
        tasks.delete(task);
        audit.record(actor.officeId(), "task", taskId.toString(), "delete", actor.id(),
                java.util.Map.of("title", task.getTitle()));
    }

    private CaseEntity requireCaseAccess(CurrentUser actor, UUID caseId) {
        CaseEntity entity = cases.findByOfficeIdAndId(actor.officeId(), caseId)
                .orElseThrow(() -> ApiException.notFound("Case not found"));
        if ("ADVOCATE".equals(actor.role()) && !actor.id().equals(entity.getAssignedAdvocateId())) {
            throw ApiException.forbidden("Advocates may access tasks only for assigned cases");
        }
        return entity;
    }
}
