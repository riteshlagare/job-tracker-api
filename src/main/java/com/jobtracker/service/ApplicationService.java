package com.jobtracker.service;

import com.jobtracker.dto.ApplicationRequest;
import com.jobtracker.dto.ApplicationResponse;
import com.jobtracker.dto.PageResponse;
import com.jobtracker.dto.StatsResponse;
import com.jobtracker.exception.ResourceNotFoundException;
import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.model.JobApplication;
import com.jobtracker.model.User;
import com.jobtracker.repository.JobApplicationRepository;
import com.jobtracker.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * All business rules for job applications. Every method receives the logged-in user's email
 * and only ever touches that user's own rows.
 */
@Service
public class ApplicationService {

    private final JobApplicationRepository applicationRepository;
    private final UserRepository userRepository;

    public ApplicationService(JobApplicationRepository applicationRepository, UserRepository userRepository) {
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ApplicationResponse create(String email, ApplicationRequest request) {
        JobApplication application = new JobApplication();
        application.setUser(findUser(email));
        apply(request, application);
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public ApplicationResponse get(String email, Long id) {
        return ApplicationResponse.from(findOwned(email, id));
    }

    @Transactional
    public ApplicationResponse update(String email, Long id, ApplicationRequest request) {
        JobApplication application = findOwned(email, id);
        apply(request, application);
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional
    public void delete(String email, Long id) {
        applicationRepository.delete(findOwned(email, id));
    }

    /** Search + filter + paging. Every filter is optional (null or blank means "ignore it"). */
    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> search(String email, ApplicationStatus status,
                                                    String text, Pageable pageable) {
        User user = findUser(email);

        Specification<JobApplication> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("user"), user));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (text != null && !text.isBlank()) {
                String like = "%" + text.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("company")), like),
                        cb.like(cb.lower(root.get("position")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ApplicationResponse> page = applicationRepository.findAll(spec, pageable)
                .map(ApplicationResponse::from);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public StatsResponse stats(String email) {
        User user = findUser(email);
        Map<ApplicationStatus, Long> byStatus = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            byStatus.put(status, applicationRepository.countByUserAndStatus(user, status));
        }
        return new StatsResponse(applicationRepository.countByUser(user), byStatus);
    }

    // ---- helpers ----

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** Someone else's application looks exactly like one that does not exist (404). */
    private JobApplication findOwned(String email, Long id) {
        return applicationRepository.findByIdAndUser(id, findUser(email))
                .orElseThrow(() -> new ResourceNotFoundException("Application " + id + " not found"));
    }

    private void apply(ApplicationRequest request, JobApplication application) {
        application.setCompany(request.company().trim());
        application.setPosition(request.position().trim());
        application.setStatus(request.status());
        application.setLocation(blankToNull(request.location()));
        application.setJobUrl(blankToNull(request.jobUrl()));
        application.setNotes(blankToNull(request.notes()));
        application.setAppliedDate(request.appliedDate());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
