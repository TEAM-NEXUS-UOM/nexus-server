package com.nexus.nexus_server.agency.repository;

import com.nexus.nexus_server.agency.entity.DispatchReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DispatchReviewRepository extends JpaRepository<DispatchReview, UUID> {
}
