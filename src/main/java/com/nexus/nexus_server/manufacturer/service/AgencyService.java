package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service

public class AgencyService {
    private final AgencyRepository agencyRepository;

    AgencyService(AgencyRepository agencyRepository){
        this.agencyRepository=agencyRepository;
    }
    public List<Agency> getAllAgencies() {
        return agencyRepository.findAll();
    }
    public Agency getAgencyById(UUID agencyId){
        return agencyRepository.findById(agencyId).orElseThrow(()->
                new IllegalArgumentException("Agency not found with ID: " + agencyId));
    }
    public Agency createAgency(Agency agency){
        agency.setActive(true);
        return agencyRepository.save(agency);
    }
    public Agency updateAgency(UUID agencyId ,Agency updateAgency){
        Agency agency= getAgencyById(agencyId);
        agency.setAgencyName(updateAgency.getAgencyName());
        agency.setContactNumber(updateAgency.getContactNumber());
        agency.setAddress(updateAgency.getAddress());
         return agencyRepository.save(agency);

    }
    public Agency deactivateAgency(UUID agencyId, UUID adminId) {
        Agency agency= getAgencyById(agencyId);
        agency.setActive(false);
        agency.setDeactivatedBy(adminId);
        agency.setDeactivatedAt(OffsetDateTime.now() );
        return agencyRepository.save(agency);
    }
    public Agency activateAgency(UUID agencyId) {
        Agency agency = getAgencyById(agencyId);
        agency.setActive(true);
        agency.setDeactivatedAt(null);
        agency.setDeactivatedBy(null);
        return agencyRepository.save(agency);
    }

    public List<Agency> getActiveAgencies(){

        return agencyRepository.findByActiveTrue();
    }
}
