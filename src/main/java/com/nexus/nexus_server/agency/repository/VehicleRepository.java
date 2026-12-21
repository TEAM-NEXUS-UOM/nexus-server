package com.nexus.nexus_server.agency.repository;

import com.nexus.nexus_server.agency.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    List<Vehicle> findByAgencyId(UUID agencyId);

    List<Vehicle> findByAgencyIdOrderByRegistrationNumberAsc(UUID agencyId);

    boolean existsByRegistrationNumber(String registrationNumber);
}
