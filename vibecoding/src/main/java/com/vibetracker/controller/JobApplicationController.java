package com.vibetracker.controller;

import com.vibetracker.model.JobApplication;
import com.vibetracker.model.JobApplicationStatus;
import com.vibetracker.repository.JobApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * REST controller for managing job applications.
 * 
 * Handles CRUD operations for job applications tracked through a hiring pipeline.
 * All endpoints validate input and return consistent error responses via GlobalExceptionHandler.
 * 
 * Status transitions: APPLIED → INTERVIEW → OFFER (or REJECTED)
 * Uses constructor injection for repository dependency.
 */
@RestController
@RequestMapping("/api/jobs")
public class JobApplicationController {

    private final JobApplicationRepository repository;

    public JobApplicationController(JobApplicationRepository repository) {
        this.repository = repository;
    }

    /**
     * List all job applications.
     * 
     * @param status Optional filter by status (APPLIED, INTERVIEW, OFFER, REJECTED).
     *               If omitted, returns all applications.
     * @return List of applications sorted by newest first (by appliedAt timestamp).
     * @throws ResponseStatusException 400 if status value is invalid.
     * 
     * Example: GET /api/jobs?status=INTERVIEW
     */
    @GetMapping
    public List<JobApplication> getAll(@RequestParam(required = false) String status) {
        JobApplicationStatus parsed = parseStatus(status, false);
        return repository.findAll(parsed);
    }

    /**
     * Retrieve a single job application by ID.
     * 
     * @param id The UUID of the application.
     * @return The application object.
     * @throws ResponseStatusException 404 if the application does not exist.
     */
    @GetMapping("/{id}")
    public JobApplication getOne(@PathVariable String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
    }

    /**
     * Create a new job application.
     * 
     * New applications always start in APPLIED status with timestamp set to now.
     * 
     * @param body JSON body with keys:
     *        - "company" (required): Company name
     *        - "role" (required): Job title or role
     *        - "notes" (optional): Additional notes (e.g., referrer, job posting URL)
     * @return 201 Created with the new application object.
     * @throws ResponseStatusException 400 if company or role is missing/empty.
     */
    @PostMapping
    public ResponseEntity<JobApplication> create(@RequestBody Map<String, String> body) {
        String company = body.get("company");
        String role = body.get("role");

        if (company == null || company.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "company is required");
        }
        if (role == null || role.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "role is required");
        }

        JobApplication app = new JobApplication(company.trim(), role.trim(), body.get("notes"));
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(app));
    }

    /**
     * Update job application details (partial update).
     * 
     * Only fields present in the request body are updated. Sets updatedAt to now.
     * 
     * @param id The UUID of the application.
     * @param body JSON body with optional keys:
     *        - "company": New company name
     *        - "role": New job title
     *        - "notes": New notes (empty string clears notes)
     * @return The updated application object.
     * @throws ResponseStatusException 404 if the application does not exist.
     * @throws ResponseStatusException 400 if company or role is provided but empty.
     */
    @PutMapping("/{id}")
    public JobApplication update(@PathVariable String id, @RequestBody Map<String, String> body) {
        JobApplication app = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        if (body.containsKey("company")) {
            String company = body.get("company");
            if (company == null || company.trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "company must not be empty");
            }
            app.setCompany(company.trim());
        }
        if (body.containsKey("role")) {
            String role = body.get("role");
            if (role == null || role.trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "role must not be empty");
            }
            app.setRole(role.trim());
        }
        if (body.containsKey("notes")) {
            app.setNotes(body.get("notes"));
        }

        app.setUpdatedAt(Instant.now());
        return repository.save(app);
    }

    /**
     * Update the status of a job application.
     * 
     * This is a dedicated endpoint for status changes only. Sets updatedAt to now.
     * 
     * @param id The UUID of the application.
     * @param body JSON body with required key:
     *        - "status": New status (APPLIED, INTERVIEW, OFFER, or REJECTED)
     * @return The updated application object.
     * @throws ResponseStatusException 404 if the application does not exist.
     * @throws ResponseStatusException 400 if status is missing, empty, or invalid.
     */
    @PatchMapping("/{id}/status")
    public JobApplication updateStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        JobApplication app = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        // parseStatus throws 400 if the value is invalid
        JobApplicationStatus newStatus = parseStatus(body.get("status"), true);
        app.setStatus(newStatus);
        app.setUpdatedAt(Instant.now());
        return repository.save(app);
    }

    /**
     * Delete a job application.
     * 
     * @param id The UUID of the application to delete.
     * @return 204 No Content on success.
     * @throws ResponseStatusException 404 if the application does not exist.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        if (!repository.deleteById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }
    }

    /**
     * Parse and validate a status string.
     * 
     * Converts a string to JobApplicationStatus enum. Used for both query parameters
     * and request body validation. Case-insensitive.
     * 
     * @param value The status string (e.g., "interview", "OFFER").
     * @param required If true, null/empty values throw 400. If false, returns null.
     * @return The parsed status enum, or null if value is empty and required=false.
     * @throws ResponseStatusException 400 if value is invalid or required=true and missing.
     */
    private JobApplicationStatus parseStatus(String value, boolean required) {
        if (value == null || value.trim().isEmpty()) {
            if (required) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
            }
            return null;
        }
        try {
            return JobApplicationStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid status. Must be one of: APPLIED, INTERVIEW, OFFER, REJECTED");
        }
    }
}
