package com.budget.controller;

import com.budget.common.Result;
import com.budget.dto.LoginRequest;
import com.budget.dto.LoginResponse;
import com.budget.dto.UserInfo;
import com.budget.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse res = authService.login(request.getUsername(), request.getPassword());
        return Result.ok(res);
    }

    @GetMapping("/me")
    public Result<UserInfo> me() {
        return Result.ok(authService.me());
    }
}
