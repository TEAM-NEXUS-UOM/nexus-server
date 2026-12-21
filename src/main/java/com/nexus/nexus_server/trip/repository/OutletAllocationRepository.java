package com.nexus.nexus_server.trip.repository;

import com.nexus.nexus_server.trip.entity.OutletAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OutletAllocationRepository extends JpaRepository<OutletAllocation, UUID> {

    List<OutletAllocation> findByTripStopIdIn(Collection<UUID> tripStopIds);
}
