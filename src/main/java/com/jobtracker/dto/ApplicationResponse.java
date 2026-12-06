package com.jobtracker.dto;

import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.model.JobApplication;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        String company,
        String position,
        ApplicationStatus status,
        String location,
        String jobUrl,
        String notes,
        LocalDate appliedDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ApplicationResponse from(JobApplication a) {
        return new ApplicationResponse(a.getId(), a.getCompany(), a.getPosition(), a.getStatus(),
                a.getLocation(), a.getJobUrl(), a.getNotes(), a.getAppliedDate(),
                a.getCreatedAt(), a.getUpdatedAt());
    }
}
