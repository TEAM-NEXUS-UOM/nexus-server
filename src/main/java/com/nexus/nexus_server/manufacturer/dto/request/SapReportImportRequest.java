package com.nexus.nexus_server.manufacturer.dto.request;

import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

public record SapReportImportRequest(

        @NotNull(message = "Excel file is required")
        MultipartFile file,

        @NotNull(message = "Report date is required")
        LocalDate reportDate

) {
}