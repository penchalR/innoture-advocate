package com.advocate.office.domain.onboarding;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfficeSignupRequestRepository extends JpaRepository<OfficeSignupRequest, UUID> {

    boolean existsByContactEmailIgnoreCaseAndStatus(String contactEmail, String status);

    List<OfficeSignupRequest> findAllByOrderByCreatedAtDesc();

    List<OfficeSignupRequest> findByStatusOrderByCreatedAtDesc(String status);
}
