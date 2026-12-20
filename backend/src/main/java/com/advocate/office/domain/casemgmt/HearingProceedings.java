package com.advocate.office.domain.casemgmt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "hearing_proceedings")
public class HearingProceedings {

    @Id
    private UUID id;

    @Column(name = "hearing_id", nullable = false, unique = true)
    private UUID hearingId;

    @Column(name = "office_id", nullable = false)
    private UUID officeId;

    @Column(name = "attended_advocate_id")
    private UUID attendedAdvocateId;

    @Column(name = "proceedings", nullable = false)
    private String proceedings;

    @Column(name = "court_directions")
    private String courtDirections;

    @Column(name = "outcome", nullable = false)
    private String outcome;

    @Column(name = "stage_id")
    private UUID stageId;

    @Column(name = "next_hearing_date")
    private LocalDate nextHearingDate;

    @Column(name = "next_purpose_id")
    private UUID nextPurposeId;

    @Column(name = "documents_required")
    private String documentsRequired;

    @Column(name = "filing_deadline")
    private LocalDate filingDeadline;

    @Column(name = "follow_up_actions")
    private String followUpActions;

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "recorded_by")
    private UUID recordedBy;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getHearingId() {
        return hearingId;
    }

    public void setHearingId(UUID hearingId) {
        this.hearingId = hearingId;
    }

    public UUID getOfficeId() {
        return officeId;
    }

    public void setOfficeId(UUID officeId) {
        this.officeId = officeId;
    }

    public UUID getAttendedAdvocateId() {
        return attendedAdvocateId;
    }

    public void setAttendedAdvocateId(UUID attendedAdvocateId) {
        this.attendedAdvocateId = attendedAdvocateId;
    }

    public String getProceedings() {
        return proceedings;
    }

    public void setProceedings(String proceedings) {
        this.proceedings = proceedings;
    }

    public String getCourtDirections() {
        return courtDirections;
    }

    public void setCourtDirections(String courtDirections) {
        this.courtDirections = courtDirections;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public UUID getStageId() {
        return stageId;
    }

    public void setStageId(UUID stageId) {
        this.stageId = stageId;
    }

    public LocalDate getNextHearingDate() {
        return nextHearingDate;
    }

    public void setNextHearingDate(LocalDate nextHearingDate) {
        this.nextHearingDate = nextHearingDate;
    }

    public UUID getNextPurposeId() {
        return nextPurposeId;
    }

    public void setNextPurposeId(UUID nextPurposeId) {
        this.nextPurposeId = nextPurposeId;
    }

    public String getDocumentsRequired() {
        return documentsRequired;
    }

    public void setDocumentsRequired(String documentsRequired) {
        this.documentsRequired = documentsRequired;
    }

    public LocalDate getFilingDeadline() {
        return filingDeadline;
    }

    public void setFilingDeadline(LocalDate filingDeadline) {
        this.filingDeadline = filingDeadline;
    }

    public String getFollowUpActions() {
        return followUpActions;
    }

    public void setFollowUpActions(String followUpActions) {
        this.followUpActions = followUpActions;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public UUID getRecordedBy() {
        return recordedBy;
    }

    public void setRecordedBy(UUID recordedBy) {
        this.recordedBy = recordedBy;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }
}
