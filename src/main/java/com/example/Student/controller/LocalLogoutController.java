
package com.example.Student.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LocalLogoutController {

    private final SecurityContextLogoutHandler logoutHandler =
            new SecurityContextLogoutHandler();

    private final CookieClearingLogoutHandler cookieClearingHandler;

    public LocalLogoutController(
            @Value("${server.servlet.session.cookie.name:JSESSIONID}")
            String sessionCookieName) {

        this.cookieClearingHandler =
                new CookieClearingLogoutHandler(sessionCookieName);
    }

    @PostMapping("/logout/local")
    public ResponseEntity<String> localLogout(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) {

        // Check whether the user is already logged out
        if (authentication == null ||
                !authentication.isAuthenticated()) {

            return ResponseEntity.ok(
                    "You are already logged out of Student application"
            );
        }

        // Clear the local Student session
        cookieClearingHandler.logout(request, response, authentication);
        logoutHandler.logout(request, response, authentication);
        SecurityContextHolder.clearContext();

        return ResponseEntity.ok(
                "Student application local logout successful"
        );
    }

    @GetMapping("/logout-success")
    public ResponseEntity<String> logoutSuccess() {
        return ResponseEntity.ok(
                "Student logout successful. Accessing /students will require Keycloak authentication."
        );
    }
}
