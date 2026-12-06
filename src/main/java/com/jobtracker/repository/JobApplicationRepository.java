package com.jobtracker.repository;

import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.model.JobApplication;
import com.jobtracker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface JobApplicationRepository
        extends JpaRepository<JobApplication, Long>, JpaSpecificationExecutor<JobApplication> {

    /** Finds an application only if it belongs to the given user. */
    Optional<JobApplication> findByIdAndUser(Long id, User user);

    long countByUser(User user);

    long countByUserAndStatus(User user, ApplicationStatus status);
}
