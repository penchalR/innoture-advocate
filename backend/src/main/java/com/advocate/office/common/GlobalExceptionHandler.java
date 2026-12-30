package com.advocate.office.common;

import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Set<String> DATE_FIELDS = Set.of("hearingDate", "dueDate", "nextHearingDate",
            "firstHearingDate", "filingDate", "registrationDate", "filingDeadline");
    private static final Set<String> SELECTION_FIELDS = Set.of("caseId", "assignedToId", "hearingPurposeId",
            "firstHearingPurposeId", "nextHearingPurposeId", "stageId", "attendedAdvocateId",
            "caseTypeId", "courtId", "clientId", "assignedAdvocateId");

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> api(ApiException ex) {
        return body(ex.status(), ex.code(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .orElse("Request validation failed");
        return body(HttpStatus.BAD_REQUEST, "validation_error", msg);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadableBody(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof MismatchedInputException invalid && !invalid.getPath().isEmpty()) {
            String field = invalid.getPath().get(invalid.getPath().size() - 1).getFieldName();
            if (field != null && invalid.getTargetType() == LocalDate.class && DATE_FIELDS.contains(field)) {
                return body(HttpStatus.BAD_REQUEST, "validation_error", field + ": Enter a valid calendar date (YYYY-MM-DD)");
            }
            if (field != null && invalid.getTargetType() == UUID.class && SELECTION_FIELDS.contains(field)) {
                return body(HttpStatus.BAD_REQUEST, "validation_error", field + ": Choose a valid option");
            }
        }
        return body(HttpStatus.BAD_REQUEST, "validation_error", "Malformed request body");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> typeMismatch(MethodArgumentTypeMismatchException ex) {
        String name = ex.getName();
        String msg = (name == null || name.isBlank())
                ? "Invalid parameter value"
                : "Invalid value for parameter '" + name + "'";
        return body(HttpStatus.BAD_REQUEST, "validation_error", msg);
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<Map<String, Object>> invalidMultipart(MultipartException ex) {
        return body(HttpStatus.BAD_REQUEST, "validation_error", "Invalid multipart upload request");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> illegalArgument(IllegalArgumentException ex) {
        return body(HttpStatus.BAD_REQUEST, "validation_error", "Invalid request");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integrity(DataIntegrityViolationException ex) {
        return body(HttpStatus.CONFLICT, "conflict", "Operation violates a data constraint");
    }

    // Security exceptions must keep their own status instead of falling into the
    // generic 500 handler below.
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> accessDenied(
            org.springframework.security.access.AccessDeniedException ex) {
        return body(HttpStatus.FORBIDDEN, "forbidden", "Not permitted for your role");
    }

    @ExceptionHandler({
            org.springframework.security.core.AuthenticationException.class,
            org.springframework.security.authentication.AuthenticationCredentialsNotFoundException.class})
    public ResponseEntity<Map<String, Object>> unauthenticated(Exception ex) {
        return body(HttpStatus.UNAUTHORIZED, "unauthorized", "Authentication required");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> noRoute(NoResourceFoundException ex) {
        return body(HttpStatus.NOT_FOUND, "not_found", "Resource not found");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> generic(Exception ex) {
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "Unexpected server error");
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String code, String message) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("code", code);
        payload.put("message", message == null ? status.getReasonPhrase() : message);
        String requestId = org.slf4j.MDC.get("requestId");
        if (requestId != null && !requestId.isBlank()) {
            payload.put("requestId", requestId);
        }
        payload.put("retryable", status == HttpStatus.TOO_MANY_REQUESTS
                || status == HttpStatus.SERVICE_UNAVAILABLE
                || status == HttpStatus.GATEWAY_TIMEOUT);
        return ResponseEntity.status(status).body(payload);
    }
}
