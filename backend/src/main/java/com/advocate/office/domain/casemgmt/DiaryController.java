package com.advocate.office.domain.casemgmt;

import com.advocate.office.common.AuthContext;
import com.advocate.office.common.BusinessClock;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DiaryController {

    private final DiaryService diaryService;
    private final AuthContext authContext;

    public DiaryController(DiaryService diaryService, AuthContext authContext) {
        this.diaryService = diaryService;
        this.authContext = authContext;
    }

    @GetMapping("/diary")
    public DiaryService.DiaryDay diary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false, defaultValue = "court") String groupBy) {
        LocalDate target = date == null ? BusinessClock.today() : date;
        return diaryService.diary(authContext.currentUser().officeId(), target, groupBy);
    }

    @GetMapping("/diary/pending-updates")
    public PendingResponse pendingUpdates() {
        var items = diaryService.pendingUpdates(authContext.currentUser().officeId());
        return new PendingResponse(items);
    }

    @GetMapping("/diary/awaiting-next-date")
    public AwaitingResponse awaitingNextDate() {
        var items = diaryService.awaitingNextDate(authContext.currentUser().officeId());
        return new AwaitingResponse(items);
    }

    @GetMapping("/summary/day")
    public DiaryService.DaySummary daySummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate target = date == null ? BusinessClock.today() : date;
        return diaryService.daySummary(authContext.currentUser().officeId(), target);
    }

    public record PendingResponse(java.util.List<DiaryService.DiaryItem> items) {}
    public record AwaitingResponse(java.util.List<DiaryService.AwaitingItem> items) {}
}
