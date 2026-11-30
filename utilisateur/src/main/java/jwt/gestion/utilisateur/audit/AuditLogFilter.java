package jwt.gestion.utilisateur.audit;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jwt.gestion.utilisateur.model.audit.AuditLog;
import jwt.gestion.utilisateur.security.JwtService;
import jwt.gestion.utilisateur.service.audit.AuditLogService;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class AuditLogFilter extends OncePerRequestFilter {

    private static final int MAX_BODY = 2000;

    private final AuditLogService auditLogService;
    private final JwtService jwtService;

    public AuditLogFilter(AuditLogService auditLogService, JwtService jwtService) {
        this.auditLogService = auditLogService;
        this.jwtService = jwtService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();

        // log uniquement l'API
        if (path == null || !path.startsWith("/api/")) return true;

        // ne jamais logger auth (évite log password)
        if (path.startsWith("/api/auth/")) return true;

        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        long start = System.currentTimeMillis();

        ContentCachingRequestWrapper req = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper res = new ContentCachingResponseWrapper(response);

        String username = null;
        String role = null;

        // extraction user/role depuis JWT si présent et valide
        String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7);
            if (jwtService.isTokenValid(token)) {
                try {
                    Claims claims = jwtService.parseClaims(token);
                    username = claims.getSubject();
                    Object r = claims.get("role");
                    role = (r == null) ? null : String.valueOf(r);
                } catch (Exception ignored) {
                }
            }
        }

        String errorMessage = null;
        try {
            filterChain.doFilter(request, response);
            // ... log success
        } catch (Exception ex) {
            // ... log failure (audit_log)
            throw ex; // IMPORTANT: ne jamais avaler
        } finally {
            long duration = System.currentTimeMillis() - start;

            AuditLog log = new AuditLog();
            log.setTimestamp(Instant.now());
            log.setUsername(username);
            log.setRole(role);
            log.setHttpMethod(request.getMethod());
            log.setPath(request.getRequestURI());
            log.setStatus(res.getStatus());
            log.setSuccess(res.getStatus() < 400);
            log.setDurationMs(duration);
            log.setIp(extractIp(request));
            log.setRequestBody(extractRequestBody(req)); // <= patch ici
            log.setErrorMessage(truncate(errorMessage, 500));

            // évite de faire tomber l'API si audit fail
            try {
                auditLogService.save(log);
            } catch (Exception ignored) {
            }

            res.copyBodyToResponse();
        }
    }

    private String extractIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        return request.getRemoteAddr();
    }

    private String extractRequestBody(ContentCachingRequestWrapper req) {
        try {
            // PATCH: ne jamais logger bodies users (passwords, reset, etc.)
            String path = req.getRequestURI();
            if (path != null && path.startsWith("/api/users")) {
                return "[omitted for security]";
            }

            byte[] buf = req.getContentAsByteArray();
            if (buf == null || buf.length == 0) return null;

            String ct = req.getContentType();

            // ne pas logger multipart / binaire
            if (ct != null && (ct.contains("multipart/form-data") || ct.contains("application/octet-stream"))) {
                return "[binary/multipart omitted]";
            }

            String body = new String(buf, StandardCharsets.UTF_8);
            return truncate(body, MAX_BODY);
        } catch (Exception e) {
            return null;
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        if (s.length() <= max) return s;
        return s.substring(0, max) + "...(truncated)";
    }
}