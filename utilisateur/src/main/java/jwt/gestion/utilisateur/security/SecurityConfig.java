package jwt.gestion.utilisateur.security;

import jwt.gestion.utilisateur.audit.AuditLogFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final AuthEntryPoint authEntryPoint;
    private final UserDetailsServiceImpl userDetailsService;
    private final AuditLogFilter auditLogFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter,
                          AuthEntryPoint authEntryPoint,
                          UserDetailsServiceImpl userDetailsService,
                          AuditLogFilter auditLogFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.authEntryPoint = authEntryPoint;
        this.userDetailsService = userDetailsService;
        this.auditLogFilter = auditLogFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(authEntryPoint))
                .authorizeHttpRequests(auth -> auth
                        // Swagger / OpenAPI
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()

                        // Auth endpoints (login/refresh)
                        .requestMatchers("/api/auth/**").permitAll()

                        // Cartographie GeoJSON (lecture)
                        .requestMatchers(HttpMethod.GET, "/api/map/**")
                        .hasAnyRole("ADMIN", "MINISTERE", "AUDITEUR", "VISITEUR")

                        // Référentiels (lecture pour tous roles)
                        .requestMatchers(HttpMethod.GET, "/api/ref/**")
                        .hasAnyRole("ADMIN", "MINISTERE", "AUDITEUR", "VISITEUR")
                        // Référentiels écriture: ADMIN seulement
                        .requestMatchers(HttpMethod.POST, "/api/ref/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/ref/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/ref/**").hasRole("ADMIN")

                        // Users: ADMIN seulement
                        .requestMatchers("/api/users/**").hasRole("ADMIN")

                        // Projets: ADMIN/MINISTERE (lecture+écriture), AUDITEUR/VISITEUR lecture
                        .requestMatchers(HttpMethod.GET, "/api/projets/**")
                        .hasAnyRole("ADMIN", "MINISTERE", "AUDITEUR", "VISITEUR")
                        .requestMatchers(HttpMethod.POST, "/api/projets/**")
                        .hasAnyRole("ADMIN", "MINISTERE")
                        .requestMatchers(HttpMethod.PUT, "/api/projets/**")
                        .hasAnyRole("ADMIN", "MINISTERE")
                        .requestMatchers(HttpMethod.DELETE, "/api/projets/**").hasRole("ADMIN")

                        // Documents projet (pattern valides)
                        .requestMatchers(HttpMethod.GET, "/api/projets/*/documents").hasAnyRole("ADMIN","MINISTERE","AUDITEUR")
                        .requestMatchers(HttpMethod.POST, "/api/projets/*/documents").hasAnyRole("ADMIN","MINISTERE")

                        .requestMatchers(HttpMethod.GET, "/api/projets/documents/**").hasAnyRole("ADMIN","MINISTERE","AUDITEUR")
                        .requestMatchers(HttpMethod.DELETE, "/api/projets/documents/**").hasAnyRole("ADMIN","MINISTERE")

                        // Suivi budgétaire: ADMIN/MINISTERE
                        .requestMatchers("/api/budgets/**").hasAnyRole("ADMIN", "MINISTERE")

                        // Suivi trimestriel:
                        .requestMatchers(HttpMethod.GET, "/api/trimestres/**")
                        .hasAnyRole("ADMIN", "MINISTERE", "AUDITEUR")
                        .requestMatchers(HttpMethod.POST, "/api/trimestres/**")
                        .hasAnyRole("ADMIN", "MINISTERE")
                        .requestMatchers(HttpMethod.PUT, "/api/trimestres/**")
                        .hasAnyRole("ADMIN", "MINISTERE")
                        .requestMatchers(HttpMethod.DELETE, "/api/trimestres/**")
                        .hasAnyRole("ADMIN", "MINISTERE")

                        // ==========================
                        // DASHBOARD (patch by-ministere)
                        // ==========================
                        // Spécifique (ADMIN only) -> DOIT être avant /api/dashboard/**
                        .requestMatchers(HttpMethod.GET, "/api/dashboard/by-ministere").hasRole("ADMIN")

                        // Dashboard standard: ADMIN/MINISTERE/AUDITEUR
                        .requestMatchers(HttpMethod.GET, "/api/dashboard/**")
                        .hasAnyRole("ADMIN", "MINISTERE", "AUDITEUR")

                        // Journal métier (lecture)
                        .requestMatchers(HttpMethod.GET, "/api/journal/**")
                        .hasAnyRole("ADMIN", "AUDITEUR")

                        // Logs: ADMIN/AUDITEUR
                        .requestMatchers(HttpMethod.GET, "/api/logs/**")
                        .hasAnyRole("ADMIN", "AUDITEUR")

                        // Exports: ADMIN/MINISTERE/AUDITEUR
                        .requestMatchers("/api/exports/**")
                        .hasAnyRole("ADMIN", "MINISTERE", "AUDITEUR")

                        // ML: ADMIN/MINISTERE
                        .requestMatchers("/api/predictions/**")
                        .hasAnyRole("ADMIN", "MINISTERE")

                        // le reste doit être authentifié
                        .anyRequest().authenticated()
                )
                // IMPORTANT: audit avant jwt pour logger aussi les 401/403
                .addFilterBefore(auditLogFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * AuthManager utilisé par AuthService (login).
     */
    @Bean
    public AuthenticationManager authenticationManager(PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
}