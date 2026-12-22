package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.common.CurrentUser;
import com.secondhand.dto.LoginRequest;
import com.secondhand.dto.RegisterRequest;
import com.secondhand.entity.User;
import com.secondhand.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<User> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<User> login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        User user = authService.login(request);
        session.setAttribute(CurrentUser.SESSION_KEY, user.getId());
        return ApiResponse.ok(user);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpSession session) {
        session.invalidate();
        return ApiResponse.ok();
    }

    @GetMapping("/me")
    public ApiResponse<User> me(HttpSession session) {
        Integer userId = CurrentUser.require(session);
        return ApiResponse.ok(authService.getById(userId));
    }
}
