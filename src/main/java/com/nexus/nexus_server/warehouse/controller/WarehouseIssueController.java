package com.nexus.nexus_server.warehouse.controller;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.WarehouseIssueRequest;
import com.nexus.nexus_server.warehouse.dto.WarehouseIssueResponse;
import com.nexus.nexus_server.warehouse.service.WarehouseIssueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/warehouse/shipment-trips/{tripId}/issues")
@PreAuthorize("hasRole('WAREHOUSE_SUPERVISOR')")
public class WarehouseIssueController {
 private final WarehouseIssueService service; public WarehouseIssueController(WarehouseIssueService service){this.service=service;}
 @GetMapping public List<WarehouseIssueResponse> list(@PathVariable UUID tripId,@AuthenticationPrincipal CustomUserDetails user){return service.list(tripId,user);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public WarehouseIssueResponse report(@PathVariable UUID tripId,@Valid @RequestBody WarehouseIssueRequest request,@AuthenticationPrincipal CustomUserDetails user){return service.report(tripId,request,user);}
}
