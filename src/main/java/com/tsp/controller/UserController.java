package com.tsp.controller;

import com.tsp.entity.User;
import com.tsp.request.*;
import com.tsp.service.ShopService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class UserController {
    private ShopService shopservice;

    @Autowired
    public UserController(ShopService shopservice) {
        this.shopservice = shopservice;
    }

    @GetMapping("/users")
    public Map<String, Object> users() {
        return shopservice.users();
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody User request) {
        return shopservice.register(request);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody User request) {
        return shopservice.login(request);
    }

    @DeleteMapping("/users/{id}")
    public Map<String, Object> deleteUser(@PathVariable int id) {
        return shopservice.deleteUser(id);
    }
}
