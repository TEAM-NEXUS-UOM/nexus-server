package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Answers "which agency does the logged-in manager belong to?" and "is this record ours?". */
@Service
public class AgencyContextService {

    private final AgencyManagerRepository agencyManagerRepository;

    public AgencyContextService(AgencyManagerRepository agencyManagerRepository) {
        this.agencyManagerRepository = agencyManagerRepository;
    }

    public UUID getManagerAgencyId(CustomUserDetails user) {
        return agencyManagerRepository.findById(user.getUserId())
                .map(AgencyManager::getAgencyId)
                .orElseThrow(() -> new AccessDeniedException("Agency manager profile not found"));
    }

    public void requireSameAgency(UUID ownerAgencyId, UUID myAgencyId, String recordName) {
        if (!myAgencyId.equals(ownerAgencyId)) {
            throw new AccessDeniedException(recordName + " belongs to another agency");
        }
    }
}
