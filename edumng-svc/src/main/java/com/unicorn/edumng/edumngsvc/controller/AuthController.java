package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.edumngsvc.dto.request.AuthLoginRequest;
import com.unicorn.edumng.edumngsvc.dto.request.AuthRefreshRequest;
import com.unicorn.edumng.edumngsvc.dto.response.AuthLoginResponse;
import com.unicorn.edumng.common.security.UserPrincipal;
import com.unicorn.edumng.edumngsvc.repository.entity.InstructorEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.InstructorRepository;
import com.unicorn.edumng.edumngsvc.service.AuthService;
import jakarta.validation.Valid;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final InstructorRepository instructorRepository;

    @PostMapping("/login")
    public ResponseEntity<AuthLoginResponse> login(@Valid @RequestBody AuthLoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthLoginResponse> refresh(@Valid @RequestBody AuthRefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponse> me() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserPrincipal up)) {
            return ResponseEntity.status(401).build();
        }
        String instructorId = up.userId();
        return instructorRepository.findById(instructorId)
                .map(i -> ResponseEntity.ok(MeResponse.builder()
                        .id(i.getInstructorId())
                        .name(i.getInstructorName())
                        .email(i.getEmail())
                        .role("INSTRUCTOR")
                        .build()))
                .orElseGet(() -> ResponseEntity.status(404).build());
    }

    @Getter
    @Builder
    public static class MeResponse {
        private String id;
        private String name;
        private String email;
        private String role;
    }
}
