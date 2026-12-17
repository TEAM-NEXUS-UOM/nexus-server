package com.nexus.nexus_server.warehouse.repository;

import com.nexus.nexus_server.warehouse.entity.OutletReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface OutletReturnRepository extends JpaRepository<OutletReturn, UUID> { }
