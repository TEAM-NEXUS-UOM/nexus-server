package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.DispatchScheduleResponse;
import com.nexus.nexus_server.warehouse.dto.WarehouseReportResponse;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;
import com.nexus.nexus_server.warehouse.entity.WarehouseReport;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseReportRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class WarehouseQueryService {
    private final DispatchScheduleRepository scheduleRepository;
    private final WarehouseReportRepository reportRepository;
    private final WarehouseAdminRepository adminRepository;
    private final WarehouseSupervisorRepository supervisorRepository;

    public WarehouseQueryService(DispatchScheduleRepository scheduleRepository,
            WarehouseReportRepository reportRepository,
            WarehouseAdminRepository adminRepository,
            WarehouseSupervisorRepository supervisorRepository) {
        this.scheduleRepository = scheduleRepository;
        this.reportRepository = reportRepository;
        this.adminRepository = adminRepository;
        this.supervisorRepository = supervisorRepository;
    }

    public List<DispatchScheduleResponse> getSchedules(CustomUserDetails user, LocalDate date) {
        UUID warehouseId = resolveWarehouseId(user);
        List<DispatchSchedule> rows = date == null
            ? scheduleRepository.findByWarehouseIdOrderByScheduledDateDesc(warehouseId)
            : scheduleRepository.findByWarehouseIdAndScheduledDateOrderByScheduledDateDesc(warehouseId, date);
        return rows.stream().map(this::toScheduleResponse).toList();
    }

    public List<WarehouseReportResponse> getReports(CustomUserDetails user) {
        UUID warehouseId = resolveWarehouseId(user);
        return reportRepository.findByWarehouseIdOrderByGeneratedAtDesc(warehouseId)
            .stream().map(this::toReportResponse).toList();
    }

    private UUID resolveWarehouseId(CustomUserDetails user) {
        return adminRepository.findById(user.getUserId()).map(a -> a.getWarehouseId())
            .or(() -> supervisorRepository.findById(user.getUserId()).map(s -> s.getWarehouseId()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                "No warehouse assignment found for the authenticated user"));
    }

    private DispatchScheduleResponse toScheduleResponse(DispatchSchedule s) {
        return new DispatchScheduleResponse(s.getScheduleId(), s.getHandoverId(), s.getWarehouseId(),
            s.getScheduledDate(), s.getCreatedBy(), s.getSupervisorId(), s.getStatus(),
            s.getCreatedAt(), s.getUpdatedAt());
    }

    private WarehouseReportResponse toReportResponse(WarehouseReport r) {
        return new WarehouseReportResponse(r.getReportId(), r.getWarehouseId(), r.getGeneratedBy(),
            r.getReportType(), r.getTitle(), r.getPeriodStart(), r.getPeriodEnd(), r.getFileUrl(), r.getGeneratedAt());
    }
}
