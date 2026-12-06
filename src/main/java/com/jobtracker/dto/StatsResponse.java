package com.jobtracker.dto;

import com.jobtracker.model.ApplicationStatus;

import java.util.Map;

public record StatsResponse(long total, Map<ApplicationStatus, Long> byStatus) {
}
