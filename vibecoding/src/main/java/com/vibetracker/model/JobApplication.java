package com.vibetracker.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a single job application tracked through the hiring pipeline.
 * 
 * Immutable after construction except via setters. Uses UUID for unique identity.
 * Tracks lifecycle with appliedAt (when created) and updatedAt (when last modified).
 * All timestamps are in UTC (Instant).
 * 
 * Status flow: APPLIED → INTERVIEW → OFFER (or REJECTED at any stage)
 */
public class JobApplication {

    private String id;
    private String company;
    private String role;
    private JobApplicationStatus status;
    private String notes;
    private Instant appliedAt;
    private Instant updatedAt;

    public JobApplication() {}

    /**
     * Create a new job application in APPLIED status.
     * 
     * @param company The company name (required).
     * @param role The job title or role (required).
     * @param notes Optional notes (defaults to empty string if null).
     */
    public JobApplication(String company, String role, String notes) {
        this.id = UUID.randomUUID().toString();
        this.company = company;
        this.role = role;
        this.notes = notes != null ? notes : "";
        // New applications always start as APPLIED
        this.status = JobApplicationStatus.APPLIED;
        this.appliedAt = Instant.now();
        this.updatedAt = this.appliedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public JobApplicationStatus getStatus() { return status; }
    public void setStatus(JobApplicationStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getAppliedAt() { return appliedAt; }
    public void setAppliedAt(Instant appliedAt) { this.appliedAt = appliedAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
