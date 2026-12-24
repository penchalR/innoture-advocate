package com.advocate.office.domain.client;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientRepository extends JpaRepository<Client, UUID> {

    @Query("select c from Client c where c.officeId = :officeId and (:pattern is null or lower(c.fullName) like :pattern or lower(c.mobile) like :pattern or lower(c.email) like :pattern) order by lower(c.fullName) asc, c.id asc")
    Page<Client> search(@Param("officeId") UUID officeId, @Param("pattern") String pattern, Pageable pageable);

    List<Client> findByOfficeIdAndIdIn(UUID officeId, List<UUID> ids);

    Optional<Client> findByOfficeIdAndId(UUID officeId, UUID id);

    long countByOfficeId(UUID officeId);
}
