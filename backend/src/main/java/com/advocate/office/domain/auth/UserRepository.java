package com.advocate.office.domain.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findFirstByEmailIgnoreCaseAndActiveTrueOrderById(String email);

    List<User> findByEmailIgnoreCaseAndActiveTrueOrderById(String email);

    List<User> findByOfficeIdOrderById(UUID officeId);

    List<User> findByOfficeIdAndRoleInAndActiveTrueOrderById(UUID officeId, List<String> roles);

    Optional<User> findByOfficeIdAndId(UUID officeId, UUID id);

    List<User> findByOfficeIdAndIdIn(UUID officeId, List<UUID> ids);

    Optional<User> findByOfficeIdAndEmailIgnoreCase(UUID officeId, String email);
}
