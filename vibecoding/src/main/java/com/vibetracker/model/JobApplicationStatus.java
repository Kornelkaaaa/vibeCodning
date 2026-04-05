package com.vibetracker.model;

// Represents the current stage of a job application in the hiring pipeline.
// Status flows roughly: APPLIED → INTERVIEW → OFFER (or REJECTED at any stage).
public enum JobApplicationStatus {
    APPLIED,
    INTERVIEW,
    OFFER,
    REJECTED
}
