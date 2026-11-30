package jwt.gestion.utilisateur.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------- Helpers ----------
    private ApiError base(HttpStatus status, String message, HttpServletRequest req) {
        return ApiError.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(req.getRequestURI())
                .build();
    }

    private ResponseEntity<ApiError> response(HttpStatus status, ApiError body) {
        return ResponseEntity.status(status).body(body);
    }

    private String rootMessage(Throwable ex) {
        Throwable cur = ex;
        while (cur.getCause() != null) cur = cur.getCause();
        String msg = cur.getMessage();
        return (msg == null || msg.isBlank()) ? ex.toString() : msg;
    }

    // ---------- Business exceptions ----------
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(NotFoundException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        return response(status, base(status, ex.getMessage(), req));
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> handleBadRequest(BadRequestException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        return response(status, base(status, ex.getMessage(), req));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> handleForbidden(ForbiddenException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.FORBIDDEN;
        return response(status, base(status, ex.getMessage(), req));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.UNAUTHORIZED;
        return response(status, base(status, ex.getMessage(), req));
    }

    // ---------- Spring Security (RBAC) ----------
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.FORBIDDEN;
        return response(status, base(status, "Access denied", req));
    }

    // ---------- JSON invalide / body illisible ----------
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        return response(status, base(status, "Invalid JSON request body", req));
    }

    // ---------- Validation (DTO @Valid) ----------
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.BAD_REQUEST;

        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fe.getField(), fe.getDefaultMessage());
        }

        ApiError body = ApiError.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message("Validation error")
                .path(req.getRequestURI())
                .fieldErrors(fieldErrors)
                .build();

        return response(status, body);
    }

    // ---------- Validation (path/query constraints) ----------
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        return response(status, base(status, ex.getMessage(), req));
    }




    // ---------- Fallback ----------
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneric(Exception ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        // En dev, garde un message utile; en prod tu peux remettre "Unexpected server error"
        return response(status, base(status, rootMessage(ex), req));
    }
    
    // ---------- DB constraints: UNIQUE / FK / NOT NULL / length ----------
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        HttpStatus status = HttpStatus.CONFLICT;

        String root = rootMessage(ex);
        String rootLower = root == null ? "" : root.toLowerCase();

        String msg = "Database constraint violation.";

        // Postgres: duplicate key value violates unique constraint "uk_xxx"
        // FK: violates foreign key constraint "fk_xxx"
        String constraint = extractQuoted(root); // "uk_xxx" or "fk_xxx"

        if (rootLower.contains("duplicate key value") && rootLower.contains("unique constraint")) {
            msg = "Code déjà utilisé (doublon).";
            if (constraint != null) msg += " Contrainte=" + constraint;
        } else if (rootLower.contains("violates foreign key") || rootLower.contains("foreign key constraint")) {
            msg = "Référence invalide (parentId introuvable).";
            if (constraint != null) msg += " Contrainte=" + constraint;
        } else if (rootLower.contains("not-null") || rootLower.contains("null value")) {
            msg = "Champ obligatoire manquant (null interdit).";
        } else if (rootLower.contains("value too long") || rootLower.contains("too long")) {
            msg = "Valeur trop longue pour la colonne (réduire code/nom).";
        }

        return response(status, base(status, msg, req));
    }

    // extrait la première chaîne entre guillemets "..."
    private String extractQuoted(String s) {
        if (s == null) return null;
        int a = s.indexOf('"');
        if (a < 0) return null;
        int b = s.indexOf('"', a + 1);
        if (b < 0) return null;
        return s.substring(a + 1, b);
    }
    
}