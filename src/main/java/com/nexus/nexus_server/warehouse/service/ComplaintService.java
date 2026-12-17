package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.ComplaintResponse;
import com.nexus.nexus_server.warehouse.dto.CreateComplaintRequest;
import com.nexus.nexus_server.warehouse.entity.Complaint;
import com.nexus.nexus_server.warehouse.enums.ComplaintStatus;
import com.nexus.nexus_server.warehouse.repository.ComplaintRepository;
import jakarta.transaction.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ComplaintService {
    private final ComplaintRepository complaintRepository;
    private final AgencyManagerRepository agencyManagerRepository;
    @PersistenceContext private EntityManager entityManager;

    public ComplaintService(ComplaintRepository complaintRepository, AgencyManagerRepository agencyManagerRepository) {
        this.complaintRepository = complaintRepository;
        this.agencyManagerRepository = agencyManagerRepository;
    }

    @Transactional
    public ComplaintResponse create(CreateComplaintRequest request, CustomUserDetails user) {
        var manager = agencyManagerRepository.findById(user.getUserId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Agency manager profile not found"));
        Complaint complaint = new Complaint();
        complaint.setAgencyId(manager.getAgencyId());
        complaint.setOutletId(request.outletId());
        complaint.setTripId(request.tripId());
        complaint.setRaisedBy(user.getUserId());
        complaint.setComplaintType(request.complaintType());
        complaint.setDescription(request.description().trim());
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint = complaintRepository.saveAndFlush(complaint);
        entityManager.refresh(complaint);
        return toResponse(complaint);
    }

    private ComplaintResponse toResponse(Complaint c) {
        return new ComplaintResponse(c.getComplaintId(), c.getAgencyId(), c.getOutletId(), c.getTripId(),
            c.getRaisedBy(), c.getComplaintType(), c.getDescription(), c.getStatus(),
            c.getResolutionNote(), c.getCreatedAt(), c.getResolvedAt());
    }
}
