package com.nexus.nexus_server.trip.repository;

import com.nexus.nexus_server.trip.entity.OutletAllocationItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OutletAllocationItemRepository extends JpaRepository<OutletAllocationItem, UUID> {

    List<OutletAllocationItem> findByAllocationIdIn(Collection<UUID> allocationIds);
}
