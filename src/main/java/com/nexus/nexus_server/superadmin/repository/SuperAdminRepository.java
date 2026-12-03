package com.nexus.nexus_server.superadmin.repository;

import com.nexus.nexus_server.superadmin.entity.SuperAdmin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SuperAdminRepository extends JpaRepository<SuperAdmin,UUID> {

}
