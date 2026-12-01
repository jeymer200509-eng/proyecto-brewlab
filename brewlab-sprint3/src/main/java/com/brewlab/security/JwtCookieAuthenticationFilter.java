package com.brewlab.security;

import com.brewlab.data.repositories.UserRepository;
import com.brewlab.domain.model.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;

/**
 * Filtro de Spring Security que autentica peticiones a partir de la cookie {@code brewlab_jwt}
 * ({@code HttpOnly; SameSite=Strict}) y valida en BD que la cuenta siga activa y coincida su
 * {@code token_version} (HU-01, HU-02, HU-03, HU-04).
 */
@Component
public class JwtCookieAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final Clock clock;

    public JwtCookieAuthenticationFilter(JwtService jwtService,
                                         UserRepository userRepository,
                                         Clock clock) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String rawJwt = extractCookie(request, JwtService.COOKIE_NAME);
            if (rawJwt != null) {
                JwtService.VerifiedToken verified = jwtService.verify(rawJwt, Instant.now(clock));
                if (verified != null) {
                    User user = userRepository.findById(verified.getUserId());
                    if (user != null
                            && user.isActive()
                            && user.getTokenVersion() == verified.getTokenVersion()
                            && user.getRole() == verified.getRole()) {
                        BrewLabUserPrincipal principal = new BrewLabUserPrincipal(user);
                        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                principal, null, principal.getAuthorities());
                        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                }
            }
        }
        filterChain.doFilter(request, response);
    }

    private static String extractCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
