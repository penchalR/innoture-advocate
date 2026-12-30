package com.advocate.office.config;

import com.advocate.office.common.BusinessClock;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Explicit local fixtures; edited accounts are preserved unless local platform restoration is authorized. */
@Component
@Profile("local & !gcp & !test & !staging & !prod & !production")
@ConditionalOnProperty(name = "app.local-bootstrap.enabled", havingValue = "true")
public class LocalDevelopmentBootstrap implements ApplicationRunner {
    static final String ADMIN_EMAIL = "admin@vakeeldesk.test";
    static final String PLATFORM_EMAIL = "platform-admin@vakeeldesk.test";
    private static final UUID ADMIN_IDENTITY = id("identity/admin");
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final Environment env;

    public LocalDevelopmentBootstrap(JdbcTemplate jdbc, PasswordEncoder encoder, Environment env) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.env = env;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDatabase.validate(env.getProperty("LOCAL_DB_URL"), env.getProperty("LOCAL_DB_USERNAME"),
                env.getProperty("LOCAL_DB_PASSWORD"));
        Boolean local = jdbc.queryForObject("""
                SELECT current_database() = 'advocate_local'
                   AND inet_server_addr() = inet '127.0.0.1'
                """, Boolean.class);
        if (!Boolean.TRUE.equals(local)) throw new IllegalStateException("Local bootstrap requires advocate_local on loopback.");
        String password = env.getProperty("LOCAL_DEMO_PASSWORD", "");
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalStateException("Set LOCAL_DEMO_PASSWORD to a local test password of 12–72 UTF-8 bytes.");
        seed(password);
    }

    void seed(String password) {
        jdbc.query("SELECT pg_advisory_xact_lock(731245901)", rs -> {});
        UUID officeA = id("office/a");
        UUID officeB = id("office/b");
        boolean hasA = officeExists(officeA);
        boolean hasB = officeExists(officeB);
        if (hasA || hasB) {
            if (!hasA || !hasB || !validExistingAdmin(password, officeA, officeB))
                throw new IllegalStateException("Local fixture offices already exist but the supplied admin credentials or memberships differ. Use the existing account or its password reset flow.");
            ensurePlatformOperator(password);
            return;
        }
        String hash = encoder.encode(password);
        insertIdentity(ADMIN_IDENTITY, ADMIN_EMAIL, "Fictional local administrator", hash);
        seedOffice("a", officeA, "Fictional Office A — Cedar Legal", hash);
        seedOffice("b", officeB, "Fictional Office B — Maple Legal", hash);
        ensurePlatformOperator(password);
    }

    private void ensurePlatformOperator(String password) {
        UUID identity = id("identity/platform-admin");
        UUID user = id("user/platform/admin");
        if (Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM user_identities WHERE id=?)", Boolean.class, identity))) {
            if (env.getProperty("app.local-bootstrap.restore-platform-admin", Boolean.class, false)) {
                restorePlatformOperator(identity, user);
            }
            return;
        }
        String hash = encoder.encode(password);
        insertIdentity(identity, PLATFORM_EMAIL, "Fictional platform operator", hash);
        UUID created = membership("platform/admin", identity, AdminBootstrapper.OFFICE_ID, PLATFORM_EMAIL,
                "Fictional platform operator", hash, "ADMIN");
        if (!created.equals(user)) throw new IllegalStateException("Unexpected local platform user ID");
        jdbc.update("UPDATE user_identities SET is_platform_admin=true WHERE id=?", identity);
        jdbc.update("UPDATE users SET is_platform_admin=true WHERE id=?", user);
    }

    private void restorePlatformOperator(UUID identity, UUID user) {
        Integer matching = jdbc.queryForObject("""
                SELECT count(*) FROM user_identities i
                  JOIN office_memberships m ON m.identity_id=i.id
                  JOIN users u ON u.id=m.legacy_user_id
                WHERE i.id=? AND i.email=? AND NOT i.legacy_conflict
                  AND m.id=? AND u.id=? AND u.email=? AND m.office_id=? AND u.office_id=m.office_id
                """, Integer.class, identity, PLATFORM_EMAIL, user, user, PLATFORM_EMAIL, AdminBootstrapper.OFFICE_ID);
        if (matching == null || matching != 1) {
            throw new IllegalStateException("The expected fictional platform operator identity or membership has changed.");
        }
        int identityChanged = jdbc.update("""
                UPDATE user_identities SET active=true, is_platform_admin=true,
                    token_version=token_version+1, updated_at=now()
                WHERE id=? AND (NOT active OR NOT is_platform_admin)
                """, identity);
        int userChanged = jdbc.update("""
                UPDATE users SET active=true, role='ADMIN', is_platform_admin=true, updated_at=now()
                WHERE id=? AND (NOT active OR role<>'ADMIN' OR NOT is_platform_admin)
                """, user);
        jdbc.update("""
                UPDATE office_memberships SET active=true, role='ADMIN',
                    token_version=token_version+1, updated_at=now()
                WHERE id=? AND (NOT active OR role<>'ADMIN' OR ?)
                """, user, identityChanged > 0 || userChanged > 0);
    }

    private boolean officeExists(UUID office) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM offices WHERE id=?)", Boolean.class, office));
    }

    private boolean validExistingAdmin(String password, UUID a, UUID b) {
        var hashes = jdbc.queryForList("""
                SELECT password_hash FROM user_identities WHERE id=? AND email=? AND active
                  AND NOT is_platform_admin AND NOT legacy_conflict
                """, String.class, ADMIN_IDENTITY, ADMIN_EMAIL);
        Integer memberships = jdbc.queryForObject("""
                SELECT count(*) FROM office_memberships m JOIN users u ON u.id=m.legacy_user_id
                WHERE m.identity_id=? AND m.office_id IN (?,?) AND m.role='ADMIN'
                  AND m.active AND u.active AND u.role='ADMIN' AND NOT u.is_platform_admin
                  AND u.office_id=m.office_id
                """, Integer.class, ADMIN_IDENTITY, a, b);
        return hashes.size() == 1 && encoder.matches(password, hashes.get(0)) && memberships != null && memberships == 2;
    }

    private void insertIdentity(UUID identity, String email, String name, String hash) {
        jdbc.update("""
                INSERT INTO user_identities(id,email,full_name,password_hash,active,is_platform_admin,legacy_conflict)
                VALUES (?,?,?,?,true,false,false)
                """, identity, email, name, hash);
    }

    private UUID membership(String key, UUID identity, UUID office, String email, String name, String hash, String role) {
        UUID user = id("user/" + key);
        jdbc.update("""
                INSERT INTO users(id,office_id,full_name,email,password_hash,role,active,is_platform_admin)
                VALUES (?,?,?,?,?,?,true,false)
                """, user, office, name, email, hash, role);
        jdbc.update("""
                INSERT INTO office_memberships(id,identity_id,office_id,legacy_user_id,role,active)
                VALUES (?,?,?,?,?,true)
                """, user, identity, office, user, role);
        return user;
    }

    private void seedOffice(String key, UUID office, String name, String hash) {
        jdbc.update("INSERT INTO offices(id,name) VALUES (?,?)", office, name);
        UUID admin = membership(key+"/admin", ADMIN_IDENTITY, office, ADMIN_EMAIL, "Fictional local administrator", hash, "ADMIN");
        String advocateEmail = "advocate-" + key + "@vakeeldesk.test";
        String assistantEmail = "assistant-" + key + "@vakeeldesk.test";
        UUID advocateIdentity = id("identity/advocate/"+key);
        UUID assistantIdentity = id("identity/assistant/"+key);
        insertIdentity(advocateIdentity, advocateEmail, "Fictional advocate " + key.toUpperCase(), hash);
        insertIdentity(assistantIdentity, assistantEmail, "Fictional assistant " + key.toUpperCase(), hash);
        UUID advocate = membership(key+"/advocate", advocateIdentity, office, advocateEmail, "Fictional advocate", hash, "ADVOCATE");
        UUID assistant = membership(key+"/assistant", assistantIdentity, office, assistantEmail, "Fictional assistant", hash, "ASSISTANT");
        UUID court = id(key+"/court"), type = id(key+"/type"), stage = id(key+"/stage"), purpose = id(key+"/purpose");
        jdbc.update("INSERT INTO courts(id,office_id,name,location) VALUES (?,?,?,?)", court,office,"Fictional District Court","Training City");
        jdbc.update("INSERT INTO case_types(id,office_id,name) VALUES (?,?,?)",type,office,"Civil");
        jdbc.update("INSERT INTO case_stages(id,office_id,name,sort_order) VALUES (?,?,?,?)",stage,office,"Evidence",1);
        jdbc.update("INSERT INTO hearing_purposes(id,office_id,name) VALUES (?,?,?)",purpose,office,"Appearance");
        LocalDate today = BusinessClock.today();
        for (int n=1; n<=4; n++) {
            String fixture = key + "/" + n;
            UUID client = id(fixture+"/client"), caseId = id(fixture+"/case"), hearing = id(fixture+"/hearing");
            String label = key.toUpperCase() + "-" + n;
            LocalDate date = today.plusDays(n-2);
            LocalDate next = n == 1 ? today.plusDays(3) : date;
            jdbc.update("INSERT INTO clients(id,office_id,full_name,email,notes) VALUES (?,?,?,?,?)",
                    client,office,"Fictional Client "+label,"client-"+key+n+"@example.test","Synthetic record for local testing.");
            jdbc.update("""
                    INSERT INTO cases(id,office_id,internal_ref,case_number,case_year,case_type_id,title,court_id,
                    client_id,stage_id,assigned_advocate_id,previous_hearing_date,next_hearing_date,status,priority,created_by,updated_by)
                    VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,'ACTIVE',?,?,?)
                    """, caseId,office,"LOCAL-"+label,"TEST-"+label,today.getYear(),type,"Fictional case "+label,court,
                    client,stage,advocate,n==1?date:null,next,n==2?"URGENT":"NORMAL",admin,admin);
            jdbc.update("""
                    INSERT INTO hearings(id,office_id,case_id,hearing_date,hearing_time,hearing_purpose_id,status,created_by)
                    VALUES (?,?,?,?,?,?,?,?)
                    """,hearing,office,caseId,date,"10:30",purpose,n==1?"COMPLETED":"SCHEDULED",admin);
            if (n==1) {
                jdbc.update("""
                        INSERT INTO hearing_proceedings(id,hearing_id,office_id,attended_advocate_id,proceedings,outcome,stage_id,
                        next_hearing_date,next_purpose_id,recorded_by) VALUES (?,?,?,?,?,'ADJOURNED',?,?,?,?)
                        """,id(fixture+"/proceedings"),hearing,office,advocate,"Fictional hearing: adjourned for evidence.",stage,next,purpose,admin);
                jdbc.update("""
                        INSERT INTO hearings(id,office_id,case_id,hearing_date,hearing_time,hearing_purpose_id,status,created_by)
                        VALUES (?,?,?,?,?,?,'SCHEDULED',?)
                        """,id(fixture+"/next"),office,caseId,next,"11:00",purpose,admin);
            }
            jdbc.update("INSERT INTO case_notes(id,office_id,case_id,note,author_id) VALUES (?,?,?,?,?)",
                    id(fixture+"/note"),office,caseId,"Fictional preparation note for "+label,advocate);
            jdbc.update("""
                    INSERT INTO tasks(id,office_id,case_id,title,assigned_to_id,due_date,priority,status,created_by)
                    VALUES (?,?,?,?,?,?,'NORMAL',?,?)
                    """,id(fixture+"/task"),office,caseId,"Prepare fictional file "+label,assistant,date,n==1?"DONE":"OPEN",admin);
        }
    }

    static UUID id(String name) {
        return UUID.nameUUIDFromBytes(("vakeeldesk-local-fixtures-v1/"+name).getBytes(StandardCharsets.UTF_8));
    }
}
