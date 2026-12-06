package com.jobtracker.dto;

import com.jobtracker.model.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Body used to create or update a job application. */
public record ApplicationRequest(
        @NotBlank(message = "Company is required")
        @Size(max = 100, message = "Company must be at most 100 characters")
        String company,

        @NotBlank(message = "Position is required")
        @Size(max = 100, message = "Position must be at most 100 characters")
        String position,

        @NotNull(message = "Status is required (APPLIED, INTERVIEW, OFFER or REJECTED)")
        ApplicationStatus status,

        @Size(max = 100, message = "Location must be at most 100 characters")
        String location,

        @Size(max = 500, message = "Job URL must be at most 500 characters")
        String jobUrl,

        @Size(max = 1000, message = "Notes must be at most 1000 characters")
        String notes,

        LocalDate appliedDate) {
}
