package com.tsp.service;

import com.tsp.entity.*;
import com.tsp.exception.ShopException;
import com.tsp.repository.*;
import com.tsp.request.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Map;
import java.util.HashMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional
public class AuthService {
    private final UserRepository users;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthService(UserRepository users, BCryptPasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, Object> login(User request) {
        requireText(request.getEmail(), "Email");
        requireText(request.getPassword(), "Password");
        User user = users.findByEmail(request.getEmail()).orElse(null);
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword()))
            throw new ShopException("Password or email not correct!", HttpStatus.UNAUTHORIZED);
        Map<String, Object> result = success(userData(user));
        result.put("token", "user_found");
        return result;
    }

    private void requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) throw new ShopException(field + " is required");
    }

    private Map<String,Object> identity(int id) {
        Map<String,Object> data = new HashMap<>();
        data.put("id", id);
        data.put("_id", id);
        return data;
    }

    private Map<String,Object> userData(User user) {
        Map<String,Object> data = identity(user.getId());
        data.put("email", user.getEmail());
        data.put("fullName", user.getFullName());
        return data;
    }

    private Map<String,Object> success(Object data) {
        Map<String,Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", data);
        return response;
    }
}
