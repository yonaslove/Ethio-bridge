package com.ethiobridge.config;

import com.ethiobridge.dto.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:http://localhost:8180/realms/ethiobridge}")
    private String issuerUri;

    @Value("${app.security.audience:ethiobridge-backend}")
    private String audience;

    @Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    private final ObjectMapper objectMapper;
    private final DemoAuthFilter demoAuthFilter;
    private final RateLimitFilter rateLimitFilter;

    public SecurityConfig(ObjectMapper objectMapper, DemoAuthFilter demoAuthFilter, RateLimitFilter rateLimitFilter) {
        this.objectMapper = objectMapper;
        this.demoAuthFilter = demoAuthFilter;
        this.rateLimitFilter = rateLimitFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(headers -> headers
                .contentTypeOptions(contentType -> {})
                .frameOptions(frame -> frame.deny())
                .xssProtection(xss -> {})
                .referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .permissionsPolicy(permissions -> permissions.policy("geolocation=(), camera=(), microphone=()"))
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(
                    "/api/v1/health",
                    "/api/v1/health/**",
                    "/api/v1/auth/**",
                    "/api/v1/api-docs/**",
                    "/api/v1/swagger-ui/**",
                    "/api/v1/swagger-ui.html",
                    "/actuator/health",
                    "/actuator/health/**",
                    "/api/v1/payments/chapa/webhook",
                    "/api/v1/files/signed/**",
                    "/ws",
                    "/ws/**"
                ).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/listings/my").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/listings").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/listings/{id:[a-f0-9\\-]+}").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/listings/{id:[a-f0-9\\-]+}/reviews").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/providers").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/providers/{id:[a-f0-9\\-]+}").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/skills", "/api/v1/categories", "/api/v1/locations").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/payments/methods").permitAll()
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .addFilterBefore(rateLimitFilter, org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class)
            .addFilterBefore(demoAuthFilter, org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class)
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(jwtAuthenticationConverter())
                    .decoder(jwtDecoder())
                )
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    ErrorResponse error = new ErrorResponse(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "UNAUTHENTICATED",
                        authException.getMessage() != null ? authException.getMessage() : "Authentication token is missing, invalid or expired",
                        request.getRequestURI()
                    );
                    objectMapper.writeValue(response.getOutputStream(), error);
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    ErrorResponse error = new ErrorResponse(
                        HttpServletResponse.SC_FORBIDDEN,
                        "FORBIDDEN",
                        "You do not have permission to access this resource",
                        request.getRequestURI()
                    );
                    objectMapper.writeValue(response.getOutputStream(), error);
                })
            );

        return http.build();
    }

    @Bean
    public org.springframework.security.crypto.password.PasswordEncoder passwordEncoder() {
        // strength=8 is still secure for web auth and ~4x faster than default 10
        return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(8);
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
        return converter;
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        if (issuerUri != null && !issuerUri.isBlank() && !issuerUri.contains("localhost")) {
            try {
                NimbusJwtDecoder jwtDecoder = JwtDecoders.fromIssuerLocation(issuerUri);
                OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuerUri);
                OAuth2TokenValidator<Jwt> withAudience = new AudienceValidator(audience);
                OAuth2TokenValidator<Jwt> delegatingValidator = new DelegatingOAuth2TokenValidator<>(withIssuer, withAudience);
                jwtDecoder.setJwtValidator(delegatingValidator);
                return jwtDecoder;
            } catch (Exception e) {
                log.warn("Keycloak OIDC issuer not reachable at {}. Operating in standalone token mode: {}", issuerUri, e.getMessage());
            }
        }
        return token -> {
            throw new org.springframework.security.oauth2.jwt.BadJwtException(
                "Keycloak OIDC not active. Authenticate via /api/v1/auth/login"
            );
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .toList();

        // If configured as wildcard '*' or contains default, also allow all onrender.com and localhost domains
        if (origins.contains("*")) {
            config.setAllowedOriginPatterns(List.of("*"));
        } else {
            config.setAllowedOrigins(origins);
            config.setAllowedOriginPatterns(List.of(
                    "https://*.onrender.com",
                    "http://localhost:*",
                    "http://127.0.0.1:*",
                    "capacitor://localhost",
                    "ionic://localhost"
            ));
        }

        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "HEAD"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Authorization", "Content-Disposition"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
