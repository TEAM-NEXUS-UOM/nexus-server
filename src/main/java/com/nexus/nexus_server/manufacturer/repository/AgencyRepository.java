package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.agency.entity.Agency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AgencyRepository extends JpaRepository<Agency, UUID> {
    List<Agency> findByActiveTrue();
}