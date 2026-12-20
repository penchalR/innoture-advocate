package com.advocate.office.domain.casemgmt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "hearings")
public class Hearing {

    @Id
    private UUID id;

    @Column(name = "office_id", nullable = false)
    private UUID officeId;

    @Column(name = "case_id", nullable = false)
    private UUID caseId;

    @Column(name = "hearing_date", nullable = false)
    private LocalDate hearingDate;

    @Column(name = "hearing_time")
    private String hearingTime;

    @Column(name = "hearing_purpose_id")
    private UUID hearingPurposeId;

    @Column(name = "court_hall")
    private String courtHall;

    @Column(name = "cause_list_no")
    private String causeListNo;

    @Column(name = "status", nullable = false)
    private String status = "SCHEDULED";

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getOfficeId() {
        return officeId;
    }

    public void setOfficeId(UUID officeId) {
        this.officeId = officeId;
    }

    public UUID getCaseId() {
        return caseId;
    }

    public void setCaseId(UUID caseId) {
        this.caseId = caseId;
    }

    public LocalDate getHearingDate() {
        return hearingDate;
    }

    public void setHearingDate(LocalDate hearingDate) {
        this.hearingDate = hearingDate;
    }

    public String getHearingTime() {
        return hearingTime;
    }

    public void setHearingTime(String hearingTime) {
        this.hearingTime = hearingTime;
    }

    public UUID getHearingPurposeId() {
        return hearingPurposeId;
    }

    public void setHearingPurposeId(UUID hearingPurposeId) {
        this.hearingPurposeId = hearingPurposeId;
    }

    public String getCourtHall() {
        return courtHall;
    }

    public void setCourtHall(String courtHall) {
        this.courtHall = courtHall;
    }

    public String getCauseListNo() {
        return causeListNo;
    }

    public void setCauseListNo(String causeListNo) {
        this.causeListNo = causeListNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
