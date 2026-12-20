package com.advocate.office.domain.task;

import com.advocate.office.common.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    public record TaskView(UUID id, UUID caseId, String title, UUID assignedToId, LocalDate dueDate,
                           String priority, String status, String completionRemarks) {}
    public record CreateTaskRequest(UUID caseId, @NotBlank String title, UUID assignedToId,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
                                    String priority) {}
    public record PatchTaskRequest(String status, String completionRemarks) {}

    private final TaskService taskService;
    private final AuthContext authContext;

    public TaskController(TaskService taskService, AuthContext authContext) {
        this.taskService = taskService;
        this.authContext = authContext;
    }

    @GetMapping
    public List<TaskView> list(@RequestParam(required = false) String status,
                               @RequestParam(required = false, defaultValue = "false") boolean overdue,
                               @RequestParam(required = false) UUID caseId) {
        UUID officeId = authContext.currentUser().officeId();
        return taskService.list(officeId, status, overdue, caseId).stream().map(TaskController::view).toList();
    }

    @PostMapping
    public TaskView create(@Valid @RequestBody CreateTaskRequest request) {
        var cu = authContext.currentUser();
        return view(taskService.create(cu.officeId(), request.caseId(), request.title(),
                request.assignedToId(), request.dueDate(), request.priority(), cu.id()));
    }

    @PatchMapping("/{id}")
    public TaskView patch(@PathVariable UUID id, @RequestBody PatchTaskRequest request) {
        var cu = authContext.currentUser();
        return view(taskService.patch(cu.officeId(), id, request.status(), request.completionRemarks(), cu.id()));
    }

    private static TaskView view(Task t) {
        return new TaskView(t.getId(), t.getCaseId(), t.getTitle(), t.getAssignedToId(), t.getDueDate(),
                t.getPriority(), t.getStatus(), t.getCompletionRemarks());
    }
}
