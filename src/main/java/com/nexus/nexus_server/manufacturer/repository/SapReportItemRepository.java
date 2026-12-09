package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.SapReportItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface SapReportItemRepository extends JpaRepository<SapReportItem, UUID> {
}