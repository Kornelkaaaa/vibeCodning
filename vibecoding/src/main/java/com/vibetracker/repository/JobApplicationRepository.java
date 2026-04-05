package com.vibetracker.repository;

import com.vibetracker.model.JobApplication;
import com.vibetracker.model.JobApplicationStatus;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory repository for job applications.
 * 
 * Uses ConcurrentHashMap for thread-safe storage. All operations maintain consistency
 * without explicit synchronization. Results are always sorted by appliedAt descending.
 * 
 * Note: This is not a JPA repository—it's a simple in-memory store suitable for
 * development and workshops. For production, replace with a Spring Data JPA repository.
 */
@Repository
public class JobApplicationRepository {

    private final Map<String, JobApplication> store = new ConcurrentHashMap<>();

    /**
     * Retrieve all applications, optionally filtered by status.
     * 
     * @param status The status filter (APPLIED, INTERVIEW, OFFER, REJECTED).
     *               If null, returns all applications regardless of status.
     * @return List of applications sorted by appliedAt descending (newest first).
     */
    public List<JobApplication> findAll(JobApplicationStatus status) {
        return store.values().stream()
                .filter(a -> status == null || a.getStatus() == status)
                .sorted(Comparator.comparing(JobApplication::getAppliedAt).reversed())
                .toList();
    }

    /**
     * Find an application by UUID.
     * 
     * @param id The application UUID.
     * @return Optional containing the application if found, empty otherwise.
     */
    public Optional<JobApplication> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    /**
     * Save or update an application.
     * 
     * Creates a new entry if the ID doesn't exist, or overwrites if it does.
     * 
     * @param application The application to save.
     * @return The saved application (same object).
     */
    public JobApplication save(JobApplication application) {
        store.put(application.getId(), application);
        return application;
    }

    /**
     * Delete an application by UUID.
     * 
     * @param id The application UUID.
     * @return true if an application was deleted, false if not found.
     */
    public boolean deleteById(String id) {
        return store.remove(id) != null;
    }
}
