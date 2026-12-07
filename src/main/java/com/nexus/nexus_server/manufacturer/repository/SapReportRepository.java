package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.SapReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface SapReportRepository extends JpaRepository<SapReport, UUID> {
}