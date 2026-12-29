
package com.example.Student.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentController {

    @GetMapping("/students")
    public String getStudents() {
        return "Welcome to Student Application!";
    }

    @GetMapping("/session-status")
    public ResponseEntity<String> checkSession(
            Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            return ResponseEntity.ok(
                    "You are logged out of Student application"
            );
        }

        return ResponseEntity.ok(
                "You are logged in to Student application"
        );
    }
}
