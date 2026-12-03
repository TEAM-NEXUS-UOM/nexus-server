
package com.nexus.nexus_server.manufacturer.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class AgencyRequest {

    @NotBlank(message = "Agency code is required")
    @Size(max = 20, message = "Agency code cannot exceed 20 characters")
    private String agencyCode;

    @NotBlank(message = "Agency name is required")
    @Size(max = 150, message = "Agency name cannot exceed 150 characters")
    private String agencyName;

    @Email(message = "Please provide a valid email address")
    @Size(max = 150, message = "Email cannot exceed 150 characters")
    private String email;

    @NotBlank(message = "Contact number is required")
    @Size(max = 20, message = "Contact number cannot exceed 20 characters")
    private String contactNumber;

    @NotBlank(message = "Address is required")
    private String address;

    @DecimalMin(value = "-90.0", message = "Latitude must be at least -90")
    @DecimalMax(value = "90.0", message = "Latitude cannot exceed 90")
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be at least -180")
    @DecimalMax(value = "180.0", message = "Longitude cannot exceed 180")
    private BigDecimal longitude;
}
