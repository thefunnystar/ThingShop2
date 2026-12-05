package com.tsp.controller;

import com.tsp.request.*;
import com.tsp.service.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class CartController {
    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @PostMapping("/cart")
    public Map<String, Object> add(@RequestBody CartRequest request) {
        return service.addToCart(request);
    }

    @PostMapping("/cart/removeitem")
    public Map<String, Object> remove(@RequestBody CartRequest request) {
        return service.removeFromCart(request);
    }

    @GetMapping("/cart/{userId}")
    public Map<String, Object> cart(@PathVariable int userId) {
        return service.cart(userId);
    }

    @DeleteMapping("/cart/{userId}")
    public Map<String, Object> clear(@PathVariable int userId) {
        return service.clearCart(userId);
    }
}
