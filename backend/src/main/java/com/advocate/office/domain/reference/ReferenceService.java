package com.advocate.office.domain.reference;

import com.advocate.office.common.ApiException;
import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.audit.AuditService;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReferenceService {

    private final CaseTypeRepository caseTypes;
    private final CourtRepository courts;
    private final CaseStageRepository stages;
    private final HearingPurposeRepository purposes;
    private final UserRepository users;
    private final AuditService audit;

    public ReferenceService(CaseTypeRepository caseTypes, CourtRepository courts,
                            CaseStageRepository stages, HearingPurposeRepository purposes,
                            UserRepository users, AuditService audit) {
        this.caseTypes = caseTypes;
        this.courts = courts;
        this.stages = stages;
        this.purposes = purposes;
        this.users = users;
        this.audit = audit;
    }

    public record ReferenceBundle(List<CaseType> caseTypes, List<Court> courts, List<CaseStage> stages,
                                 List<HearingPurpose> purposes, List<User> advocates) {}

    public ReferenceBundle bundle(UUID officeId) {
        return new ReferenceBundle(caseTypes.findByOfficeIdOrderByName(officeId),
                courts.findByOfficeIdOrderByName(officeId),
                stages.findByOfficeIdOrderBySortOrder(officeId),
                purposes.findByOfficeIdOrderByName(officeId),
                users.findByOfficeIdAndRoleInAndActiveTrueOrderById(officeId, List.of("ADMIN", "ADVOCATE")));
    }

    public CaseType caseType(UUID officeId, UUID id) {
        return id == null ? null : caseTypes.findByOfficeIdAndId(officeId, id)
                .orElseThrow(() -> ApiException.badRequest("Unknown case type"));
    }

    public Court court(UUID officeId, UUID id) {
        return id == null ? null : courts.findByOfficeIdAndId(officeId, id)
                .orElseThrow(() -> ApiException.badRequest("Unknown court"));
    }

    public CaseStage stage(UUID officeId, UUID id) {
        return id == null ? null : stages.findByOfficeIdAndId(officeId, id)
                .orElseThrow(() -> ApiException.badRequest("Unknown case stage"));
    }

    public HearingPurpose purpose(UUID officeId, UUID id) {
        return id == null ? null : purposes.findByOfficeIdAndId(officeId, id)
                .orElseThrow(() -> ApiException.badRequest("Unknown hearing purpose"));
    }

    public String courtName(UUID officeId, UUID courtId) {
        return courtId == null ? null
                : courts.findByOfficeIdAndId(officeId, courtId).map(Court::getName).orElse(null);
    }

    public String caseTypeName(UUID officeId, UUID id) {
        return id == null ? null
                : caseTypes.findByOfficeIdAndId(officeId, id).map(CaseType::getName).orElse(null);
    }

    public String stageName(UUID officeId, UUID id) {
        return id == null ? null
                : stages.findByOfficeIdAndId(officeId, id).map(CaseStage::getName).orElse(null);
    }

    public String purposeName(UUID officeId, UUID id) {
        return id == null ? null
                : purposes.findByOfficeIdAndId(officeId, id).map(HearingPurpose::getName).orElse(null);
    }

    @Transactional
    public Court createCourt(UUID officeId, String name, String location, UUID actorId) {
        Court court = new Court();
        apply(court, officeId, name);
        court.setLocation(location);
        Court saved = courts.save(court);
        audit.record(officeId, "court", saved.getId().toString(), "create", actorId,
                java.util.Map.of("name", name));
        return saved;
    }

    @Transactional
    public CaseType createCaseType(UUID officeId, String name, UUID actorId) {
        CaseType entity = new CaseType();
        apply(entity, officeId, name);
        CaseType saved = caseTypes.save(entity);
        audit.record(officeId, "case_type", saved.getId().toString(), "create", actorId,
                java.util.Map.of("name", name));
        return saved;
    }

    @Transactional
    public CaseStage createStage(UUID officeId, String name, int sortOrder, UUID actorId) {
        CaseStage entity = new CaseStage();
        apply(entity, officeId, name);
        entity.setSortOrder(sortOrder);
        CaseStage saved = stages.save(entity);
        audit.record(officeId, "case_stage", saved.getId().toString(), "create", actorId,
                java.util.Map.of("name", name));
        return saved;
    }

    @Transactional
    public HearingPurpose createPurpose(UUID officeId, String name, UUID actorId) {
        HearingPurpose entity = new HearingPurpose();
        apply(entity, officeId, name);
        HearingPurpose saved = purposes.save(entity);
        audit.record(officeId, "hearing_purpose", saved.getId().toString(), "create", actorId,
                java.util.Map.of("name", name));
        return saved;
    }

    private void apply(ReferenceEntity entity, UUID officeId, String name) {
        if (name == null || name.isBlank()) {
            throw ApiException.badRequest("name is required");
        }
        entity.setId(UUID.randomUUID());
        entity.setOfficeId(officeId);
        entity.setName(name.trim());
    }
}
