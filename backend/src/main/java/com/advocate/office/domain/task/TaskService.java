package com.advocate.office.domain.task;

import com.advocate.office.common.ApiException;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.auth.UserRepository;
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

    public List<Task> list(UUID officeId, String status, boolean overdueOnly, UUID caseId) {
        if (overdueOnly) {
            return tasks.findByOfficeIdAndStatusInAndDueDateLessThanOrderByDueDateAsc(
                    officeId, List.of("OPEN", "IN_PROGRESS"), LocalDate.now());
        }
        if (status != null && !status.isBlank()) {
            List<Task> filtered = tasks.findByOfficeIdAndStatusOrderByDueDateAsc(officeId, status);
            return caseId == null ? filtered : filtered.stream().filter(t -> caseId.equals(t.getCaseId())).toList();
        }
        List<Task> all = caseId == null
                ? tasks.findByOfficeIdOrderByDueDateAsc(officeId)
                : tasks.findByOfficeIdAndCaseIdOrderByDueDateAsc(officeId, caseId);
        return all;
    }

    @Transactional
    public Task create(UUID officeId, UUID caseId, String title, UUID assignedToId, LocalDate dueDate,
                      String priority, UUID actorId) {
        if (title == null || title.isBlank()) {
            throw ApiException.badRequest("title is required");
        }
        if (priority != null && !PRIORITIES.contains(priority)) {
            throw ApiException.badRequest("priority must be NORMAL, HIGH or URGENT");
        }
        if (caseId != null) {
            cases.findByOfficeIdAndId(officeId, caseId)
                    .orElseThrow(() -> ApiException.notFound("Case not found"));
        }
        if (assignedToId != null) {
            users.findByOfficeIdAndId(officeId, assignedToId)
                    .orElseThrow(() -> ApiException.badRequest("Unknown assignee"));
        }
        Task task = new Task();
        task.setId(UUID.randomUUID());
        task.setOfficeId(officeId);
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
        audit.record(officeId, "task", saved.getId().toString(), "create", actorId,
                java.util.Map.of("title", saved.getTitle()));
        return saved;
    }

    @Transactional
    public Task patch(UUID officeId, UUID taskId, String status, String completionRemarks, UUID actorId) {
        Task task = tasks.findByOfficeIdAndId(officeId, taskId)
                .orElseThrow(() -> ApiException.notFound("Task not found"));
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
        audit.record(officeId, "task", saved.getId().toString(), "update", actorId,
                java.util.Map.of("status", saved.getStatus()));
        return saved;
    }
}
