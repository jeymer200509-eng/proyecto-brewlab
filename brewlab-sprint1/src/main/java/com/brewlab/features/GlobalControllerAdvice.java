package com.brewlab.features;

import com.brewlab.domain.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Inyecta el usuario autenticado, mensajes flash stateless y el token CSRF de Spring Security
 * en el modelo de todas las plantillas Thymeleaf.
 */
@ControllerAdvice
public class GlobalControllerAdvice {

    @ModelAttribute
    public void populateCommonAttributes(Model model,
                                         Authentication authentication,
                                         HttpServletRequest req,
                                         HttpServletResponse resp) {
        User currentUser = ControllerSupport.currentUser(authentication);
        if (currentUser != null) {
            model.addAttribute("currentUser", currentUser);
        }

        // Materializa el token CSRF antes de renderizar Thymeleaf para emitir la cookie XSRF-TOKEN
        CsrfToken csrf = (CsrfToken) req.getAttribute("_csrf");
        if (csrf != null) {
            csrf.getToken();
            model.addAttribute("_csrf", csrf);
        }

        String rawFlash = ControllerSupport.getCookieValue(req, ControllerSupport.COOKIE_FLASH);
        if (rawFlash != null && !rawFlash.isEmpty()) {
            ResponseCookie clear = ResponseCookie.from(ControllerSupport.COOKIE_FLASH, "")
                    .httpOnly(true)
                    .secure(req.isSecure())
                    .sameSite("Strict")
                    .path("/")
                    .maxAge(0)
                    .build();
            resp.addHeader(HttpHeaders.SET_COOKIE, clear.toString());
            int sep = rawFlash.indexOf('|');
            if (sep > 0) {
                try {
                    model.addAttribute("flashType", rawFlash.substring(0, sep));
                    model.addAttribute("flashMessage",
                            URLDecoder.decode(rawFlash.substring(sep + 1), StandardCharsets.UTF_8));
                } catch (Exception ignored) {
                }
            }
        }
    }
}
