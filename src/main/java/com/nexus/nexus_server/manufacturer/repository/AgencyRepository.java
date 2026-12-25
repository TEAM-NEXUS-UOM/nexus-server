package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.agency.entity.Agency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AgencyRepository extends JpaRepository<Agency, UUID> {

    // Existing methods
    List<Agency> findByActiveTrue();

    Optional<Agency> findByAgencyCode(String agencyCode);

    // Agency management methods
    List<Agency> findByActiveTrueOrderByAgencyNameAsc();

    boolean existsByAgencyCodeIgnoreCase(String agencyCode);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByAgencyCodeIgnoreCaseAndAgencyIdNot(
            String agencyCode,
            UUID agencyId
    );

    boolean existsByEmailIgnoreCaseAndAgencyIdNot(
            String email,
            UUID agencyId
    );
}