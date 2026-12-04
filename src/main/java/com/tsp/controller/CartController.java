package com.tsp.controller;

import com.tsp.entity.User;
import com.tsp.request.*;
import com.tsp.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class CartController {
    private ShopService shopService;
    @Autowired
    public CartController(ShopService shopService) { this.shopService = shopService; }

    @PostMapping("/cart") public Map<String,Object> add(@RequestBody CartRequest request) { return shopService.addToCart(request); }
    @PostMapping("/cart/removeitem") public Map<String,Object> remove(@RequestBody CartRequest request) { return shopService.removeFromCart(request); }
    @GetMapping("/cart/{userId}") public Map<String,Object> cart(@PathVariable int userId) { return shopService.cart(userId); }
    @DeleteMapping("/cart/{userId}") public Map<String,Object> clear(@PathVariable int userId) { return shopService.clearCart(userId); }
}
