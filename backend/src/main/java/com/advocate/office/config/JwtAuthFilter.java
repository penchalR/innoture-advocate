package com.advocate.office.config;

import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.auth.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository users;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public JwtAuthFilter(JwtService jwtService, UserRepository users,
                         org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.users = users;
        this.jwtService = jwtService;
        this.jdbc = jdbc;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                JwtService.ParsedToken parsed = jwtService.parseDetailed(header.substring(7));
                if (!"access".equals(parsed.purpose()) || parsed.user() == null) {
                    throw new IllegalStateException("Token purpose not valid for API access");
                }
                CurrentUser user = parsed.user();
                var account = users.findByOfficeIdAndId(user.officeId(), user.id());
                if (account.isEmpty() || !Boolean.TRUE.equals(account.get().getActive())
                        || !user.role().equals(account.get().getRole())) {
                    throw new IllegalStateException("Session no longer valid");
                }
                if (parsed.tokenVersion() != null && jdbc != null) {
                    Integer valid = jdbc.queryForObject("""
                            SELECT count(*)
                              FROM office_memberships m
                              JOIN user_identities i ON i.id = m.identity_id
                             WHERE m.legacy_user_id = ?
                               AND m.office_id = ?
                               AND m.active = true
                               AND i.active = true
                               AND m.role = ?
                               AND (i.token_version + m.token_version) = ?
                            """, Integer.class, user.id(), user.officeId(), user.role(), parsed.tokenVersion());
                    if (valid == null || valid == 0) {
                        throw new IllegalStateException("Session invalidated by access or password change");
                    }
                }
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        user, null, List.of(() -> "ROLE_" + user.role()));
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (RuntimeException ex) {
                SecurityContextHolder.clearContext();
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                String requestId = org.slf4j.MDC.get(RequestIdFilter.MDC_KEY);
                if (requestId != null && !requestId.isBlank()) {
                    response.getWriter().write(
                            "{\"code\":\"unauthorized\",\"message\":\"Invalid or expired token\",\"requestId\":\""
                                    + requestId + "\",\"retryable\":false}");
                } else {
                    response.getWriter().write(
                            "{\"code\":\"unauthorized\",\"message\":\"Invalid or expired token\",\"retryable\":false}");
                }
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
