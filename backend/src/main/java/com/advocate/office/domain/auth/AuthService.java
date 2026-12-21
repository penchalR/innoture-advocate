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

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public record LoginResult(String token, UUID id, String fullName, String email, String role) {}

    public LoginResult login(String email, String password) {
        User user = userRepository.findFirstByEmailIgnoreCaseAndActiveTrueOrderById(email)
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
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
        return userRepository.save(user);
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
        return userRepository.save(user);
    }

    public List<User> advocates(UUID officeId) {
        return userRepository.findByOfficeIdAndRoleInAndActiveTrueOrderById(officeId, List.of("ADMIN", "ADVOCATE"));
    }
}
