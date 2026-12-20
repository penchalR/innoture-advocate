package com.advocate.office.domain.task;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByOfficeIdOrderByDueDateAsc(UUID officeId);

    List<Task> findByOfficeIdAndStatusOrderByDueDateAsc(UUID officeId, String status);

    List<Task> findByOfficeIdAndCaseIdOrderByDueDateAsc(UUID officeId, UUID caseId);

    List<Task> findByOfficeIdAndStatusInAndDueDateLessThanOrderByDueDateAsc(UUID officeId, List<String> statuses,
                                                                          LocalDate date);

    Optional<Task> findByOfficeIdAndId(UUID officeId, UUID id);

    long countByOfficeIdAndStatusInAndDueDateLessThan(UUID officeId, List<String> statuses, LocalDate date);
}
