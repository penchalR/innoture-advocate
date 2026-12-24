package com.advocate.office.domain.casemgmt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "cases")
public class CaseEntity {

    @Id
    private UUID id;

    @Column(name = "office_id", nullable = false)
    private UUID officeId;

    @Column(name = "internal_ref", nullable = false)
    private String internalRef;

    @Column(name = "case_number", nullable = false)
    private String caseNumber;

    @Column(name = "case_year")
    private Integer caseYear;

    @Column(name = "cnr_no")
    private String cnrNo;

    @Column(name = "case_type_id")
    private UUID caseTypeId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "court_id")
    private UUID courtId;

    @Column(name = "court_hall")
    private String courtHall;

    @Column(name = "judge_name")
    private String judgeName;

    @Column(name = "client_id")
    private UUID clientId;

    @Column(name = "representing_party")
    private String representingParty;

    @Column(name = "opposite_party")
    private String oppositeParty;

    @Column(name = "opposite_advocate")
    private String oppositeAdvocate;

    @Column(name = "filing_date")
    private LocalDate filingDate;

    @Column(name = "registration_date")
    private LocalDate registrationDate;

    @Column(name = "stage_id")
    private UUID stageId;

    @Column(name = "assigned_advocate_id")
    private UUID assignedAdvocateId;

    @Column(name = "previous_hearing_date")
    private LocalDate previousHearingDate;

    @Column(name = "next_hearing_date")
    private LocalDate nextHearingDate;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    @Column(name = "priority", nullable = false)
    private String priority = "NORMAL";

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "archived", nullable = false)
    private Boolean archived = false;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "version_lock", nullable = false)
    private Integer versionLock = 0;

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

    public String getInternalRef() {
        return internalRef;
    }

    public void setInternalRef(String internalRef) {
        this.internalRef = internalRef;
    }

    public String getCaseNumber() {
        return caseNumber;
    }

    public void setCaseNumber(String caseNumber) {
        this.caseNumber = caseNumber;
    }

    public Integer getCaseYear() {
        return caseYear;
    }

    public void setCaseYear(Integer caseYear) {
        this.caseYear = caseYear;
    }

    public String getCnrNo() {
        return cnrNo;
    }

    public void setCnrNo(String cnrNo) {
        this.cnrNo = cnrNo;
    }

    public UUID getCaseTypeId() {
        return caseTypeId;
    }

    public void setCaseTypeId(UUID caseTypeId) {
        this.caseTypeId = caseTypeId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public UUID getCourtId() {
        return courtId;
    }

    public void setCourtId(UUID courtId) {
        this.courtId = courtId;
    }

    public String getCourtHall() {
        return courtHall;
    }

    public void setCourtHall(String courtHall) {
        this.courtHall = courtHall;
    }

    public String getJudgeName() {
        return judgeName;
    }

    public void setJudgeName(String judgeName) {
        this.judgeName = judgeName;
    }

    public UUID getClientId() {
        return clientId;
    }

    public void setClientId(UUID clientId) {
        this.clientId = clientId;
    }

    public String getRepresentingParty() {
        return representingParty;
    }

    public void setRepresentingParty(String representingParty) {
        this.representingParty = representingParty;
    }

    public String getOppositeParty() {
        return oppositeParty;
    }

    public void setOppositeParty(String oppositeParty) {
        this.oppositeParty = oppositeParty;
    }

    public String getOppositeAdvocate() {
        return oppositeAdvocate;
    }

    public void setOppositeAdvocate(String oppositeAdvocate) {
        this.oppositeAdvocate = oppositeAdvocate;
    }

    public LocalDate getFilingDate() {
        return filingDate;
    }

    public void setFilingDate(LocalDate filingDate) {
        this.filingDate = filingDate;
    }

    public LocalDate getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDate registrationDate) {
        this.registrationDate = registrationDate;
    }

    public UUID getStageId() {
        return stageId;
    }

    public void setStageId(UUID stageId) {
        this.stageId = stageId;
    }

    public UUID getAssignedAdvocateId() {
        return assignedAdvocateId;
    }

    public void setAssignedAdvocateId(UUID assignedAdvocateId) {
        this.assignedAdvocateId = assignedAdvocateId;
    }

    public LocalDate getPreviousHearingDate() {
        return previousHearingDate;
    }

    public void setPreviousHearingDate(LocalDate previousHearingDate) {
        this.previousHearingDate = previousHearingDate;
    }

    public LocalDate getNextHearingDate() {
        return nextHearingDate;
    }

    public void setNextHearingDate(LocalDate nextHearingDate) {
        this.nextHearingDate = nextHearingDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public Boolean getArchived() {
        return archived;
    }

    public void setArchived(Boolean archived) {
        this.archived = archived;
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

    public UUID getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(UUID updatedBy) {
        this.updatedBy = updatedBy;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getVersionLock() {
        return versionLock;
    }

    public void setVersionLock(Integer versionLock) {
        this.versionLock = versionLock;
    }
}
