package com.advocate.office.domain.auth;

import com.advocate.office.common.ApiException;
import com.advocate.office.config.JwtService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Set<String> ROLES = Set.of("ADMIN", "ADVOCATE", "ASSISTANT");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final IdentityService identityService;

    @org.springframework.beans.factory.annotation.Autowired
    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, IdentityService identityService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.identityService = identityService;
    }

    public record LoginResult(String token, UUID id, String fullName, String email, String role) {}

    public LoginResult login(String email, String password) {
        return login(email, password, null);
    }

    /**
     * DEF-002 safe fail-closed login: if multiple active accounts share the same email across
     * offices and no officeId is supplied, reject with 409 ambiguous_account instead of
     * arbitrarily authenticating whichever UUID sorts first. Never merges identities.
     */
    public LoginResult login(String email, String password, UUID officeId) {
        User user;
        if (officeId != null) {
            user = userRepository.findByOfficeIdAndEmailIgnoreCase(officeId, email)
                    .filter(u -> Boolean.TRUE.equals(u.getActive()))
                    .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        } else {
            List<User> matches = userRepository.findByEmailIgnoreCaseAndActiveTrueOrderById(email);
            if (matches.isEmpty()) {
                throw ApiException.unauthorized("Invalid email or password");
            }
            if (matches.size() > 1) {
                throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "ambiguous_account",
                        "Multiple offices match this email address. Please specify officeId to sign in.");
            }
            user = matches.get(0);
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }
        String token = jwtService.createToken(user.getId(), user.getOfficeId(), user.getEmail(), user.getRole());
        return new LoginResult(token, user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }

    public User officeUser(UUID officeId, UUID userId) {
        return userRepository.findByOfficeIdAndId(officeId, userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
    }

    public List<User> officeUsers(UUID officeId) {
        return userRepository.findByOfficeIdOrderById(officeId);
    }

    @Transactional
    public User createUser(UUID officeId, String fullName, String email, String password, String role) {
        if (!ROLES.contains(role)) {
            throw ApiException.badRequest("role must be one of ADMIN, ADVOCATE, ASSISTANT");
        }
        if (userRepository.findByOfficeIdAndEmailIgnoreCase(officeId, email).isPresent()) {
            throw ApiException.conflict("A user with this email already exists in the office");
        }
        if (identityService.hasGlobalIdentity(email)) {
            throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "use_invitation",
                    "An account with this email already exists on VakeelDesk. Invite the user instead so they can verify ownership.");
        }
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setOfficeId(officeId);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setActive(true);
        user.setCreatedAt(java.time.LocalDateTime.now());
        user.setUpdatedAt(user.getCreatedAt());
        User saved = userRepository.saveAndFlush(user);
        identityService.ensureIdentityAndMembership(saved);
        return saved;
    }

    @Transactional
    public User patchUser(UUID officeId, UUID userId, Boolean active, String role) {
        User user = officeUser(officeId, userId);
        if (role != null) {
            if (!ROLES.contains(role)) {
                throw ApiException.badRequest("role must be one of ADMIN, ADVOCATE, ASSISTANT");
            }
            user.setRole(role);
        }
        if (active != null) {
            user.setActive(active);
        }
        user.setUpdatedAt(java.time.LocalDateTime.now());
        User saved = userRepository.save(user);
        identityService.syncUserUpdate(saved);
        return saved;
    }

    public List<User> advocates(UUID officeId) {
        return userRepository.findByOfficeIdAndRoleInAndActiveTrueOrderById(officeId, List.of("ADMIN", "ADVOCATE"));
    }
}
