package com.jobtracker.controller;

import com.jobtracker.dto.ApplicationRequest;
import com.jobtracker.dto.ApplicationResponse;
import com.jobtracker.dto.PageResponse;
import com.jobtracker.dto.StatsResponse;
import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.service.ApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
@Tag(name = "Job applications")
public class ApplicationController {

    private static final int MAX_PAGE_SIZE = 50;

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    @Operation(summary = "List my applications (search, filter by status, paging)")
    public PageResponse<ApplicationResponse> list(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(name = "q", required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by("createdAt").descending());
        return applicationService.search(principal.getUsername(), status, search, pageable);
    }

    @GetMapping("/stats")
    @Operation(summary = "Counts of my applications per status")
    public StatsResponse stats(@AuthenticationPrincipal UserDetails principal) {
        return applicationService.stats(principal.getUsername());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one of my applications")
    public ApplicationResponse get(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        return applicationService.get(principal.getUsername(), id);
    }

    @PostMapping
    @Operation(summary = "Add a job application")
    public ResponseEntity<ApplicationResponse> create(@AuthenticationPrincipal UserDetails principal,
                                                      @Valid @RequestBody ApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.create(principal.getUsername(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update one of my applications")
    public ApplicationResponse update(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id,
                                      @Valid @RequestBody ApplicationRequest request) {
        return applicationService.update(principal.getUsername(), id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete one of my applications")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        applicationService.delete(principal.getUsername(), id);
        return ResponseEntity.noContent().build();
    }
}
