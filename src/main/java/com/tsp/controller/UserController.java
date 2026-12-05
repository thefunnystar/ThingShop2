package com.tsp.controller;

import com.tsp.entity.User;
import com.tsp.request.*;
import com.tsp.service.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class UserController {
    private final UserService service;
    private final AuthService authService;

    public UserController(UserService service, AuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    @GetMapping("/users")
    public Map<String, Object> users() {
        return service.users();
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody User request) {
        return service.register(request);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody User request) {
        return authService.login(request);
    }

    @DeleteMapping("/users/{id}")
    public Map<String, Object> deleteUser(@PathVariable int id) {
        return service.deleteUser(id);
    }
}
