package com.brewlab.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * Configuración de Spring Security sin estado de sesión HTTP:
 * <ul>
 *   <li>Autenticación por JWT firmado ({@code HS256}) en cookie {@code HttpOnly; SameSite=Strict}.</li>
 *   <li>Protección CSRF por cookie ({@link CookieCsrfTokenRepository}) para formularios Thymeleaf.</li>
 *   <li>Autorización por perfiles en servidor ({@code ROLE_ADMIN} en {@code /app/admin/**}, HU-04).</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtCookieAuthenticationFilter jwtFilter) throws Exception {
        CookieCsrfTokenRepository csrfRepo = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepo.setCookiePath("/");
        CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
        requestHandler.setCsrfRequestAttributeName("_csrf");

        http
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf
                    .csrfTokenRepository(csrfRepo)
                    .csrfTokenRequestHandler(requestHandler)
                    // Con JWT stateless en JwtCookieAuthenticationFilter, SessionManagementFilter
                    // vería containsContext==false en cada GET autenticado y rotaría XSRF-TOKEN.
                    .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
            .headers(headers -> headers.frameOptions(frame -> frame.deny()))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/", "/auth/**", "/assets/**", "/error").permitAll()
                    .requestMatchers("/app/admin/**").hasRole("ADMIN")
                    .requestMatchers("/app/**").authenticated()
                    .anyRequest().permitAll())
            .exceptionHandling(ex -> ex
                    .authenticationEntryPoint((request, response, authException) -> {
                        ResponseCookie clear = ResponseCookie.from(JwtService.COOKIE_NAME, "")
                                .httpOnly(true)
                                .secure(request.isSecure())
                                .sameSite("Strict")
                                .path("/")
                                .maxAge(0)
                                .build();
                        response.addHeader(HttpHeaders.SET_COOKIE, clear.toString());
                        response.sendRedirect(request.getContextPath() + "/auth/login");
                    })
                    .accessDeniedHandler((request, response, accessDeniedException) ->
                            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                                    "Acceso denegado: esta ruta requiere perfil Administrador.")))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
