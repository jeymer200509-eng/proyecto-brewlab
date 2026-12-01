package com.brewlab.features;

import com.brewlab.domain.model.User;
import com.brewlab.security.BrewLabUserPrincipal;
import com.brewlab.security.JwtService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Utilidades comunes para controladores Spring MVC sin estado de sesión HTTP. */
public final class ControllerSupport {
    public static final String COOKIE_FLASH = "brewlab_s2_flash";

    private ControllerSupport() {
    }

    public static User currentUser(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof BrewLabUserPrincipal principal) {
            return principal.getUser();
        }
        return null;
    }

    public static String redirectWithFlash(HttpServletRequest req, HttpServletResponse resp,
                                           String path, String type, String message) {
        try {
            String payload = type + "|" + URLEncoder.encode(message, StandardCharsets.UTF_8);
            ResponseCookie cookie = ResponseCookie.from(COOKIE_FLASH, payload)
                    .httpOnly(true)
                    .secure(req.isSecure())
                    .sameSite("Strict")
                    .path("/")
                    .maxAge(60)
                    .build();
            resp.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        } catch (Exception ignored) {
        }
        return "redirect:" + path;
    }

    public static void setJwtCookie(HttpServletRequest req, HttpServletResponse resp,
                                    String jwt, int maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(JwtService.COOKIE_NAME, jwt)
                .httpOnly(true)
                .secure(req.isSecure())
                .sameSite("Strict")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
        resp.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public static void clearJwtCookie(HttpServletRequest req, HttpServletResponse resp) {
        ResponseCookie cookie = ResponseCookie.from(JwtService.COOKIE_NAME, "")
                .httpOnly(true)
                .secure(req.isSecure())
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
        resp.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public static String getCookieValue(HttpServletRequest req, String name) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (name.equals(c.getName())) {
                return c.getValue();
            }
        }
        return null;
    }

    public static String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    public static Double parseDoubleOrNull(String raw) throws NumberFormatException {
        String t = trimOrNull(raw);
        if (t == null) {
            return null;
        }
        return Double.valueOf(t.replace(',', '.'));
    }

    public static Integer parseIntOrNull(String raw) throws NumberFormatException {
        String t = trimOrNull(raw);
        if (t == null) {
            return null;
        }
        return Integer.valueOf(t);
    }

    public static LocalDate parseDateOrNull(String raw) throws DateTimeParseException {
        String t = trimOrNull(raw);
        if (t == null) {
            return null;
        }
        return LocalDate.parse(t);
    }
}
