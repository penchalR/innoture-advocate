package com.advocate.office.domain.ai;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AiUsage {
    private final JdbcTemplate db;
    AiUsage(JdbcTemplate db) { this.db = db; }

    @Transactional
    public UUID reserve(CurrentUser user, UUID operation, int part, String task, AiRoute route, int tokens) {
        int updated = db.update("""
                INSERT INTO ai_daily_usage(office_id, usage_day, reserved_tokens)
                SELECT ?, ?, ? WHERE ? <= ?
                ON CONFLICT (office_id, usage_day) DO UPDATE
                SET reserved_tokens = ai_daily_usage.reserved_tokens + EXCLUDED.reserved_tokens
                WHERE ai_daily_usage.reserved_tokens + EXCLUDED.reserved_tokens <= ?
                """, user.officeId(), LocalDate.now(ZoneOffset.UTC), tokens, tokens, route.dailyLimit(), route.dailyLimit());
        if (updated == 0) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "ai_office_quota", "Office daily AI allowance exhausted.");
        UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO ai_attempts(id, office_id, user_id, operation_id, part, task, provider, model, reserved_tokens)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, id, user.officeId(), user.id(), operation, part, task, route.provider(), route.model(), tokens);
        return id;
    }

    void finish(UUID id, String outcome, Integer input, Integer output) {
        db.update("UPDATE ai_attempts SET outcome=?, input_tokens=?, output_tokens=?, finished_at=now() WHERE id=?", outcome, input, output, id);
    }
}
