package com.tsp.controller;

import com.tsp.entity.User;
import com.tsp.request.*;
import com.tsp.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class StoreController {
    private ShopService shopService;

    @Autowired
    public StoreController(ShopService shopService) {
        this.shopService = shopService;
    }

    @GetMapping("/stores")
    public Map<String, Object> stores() {
        return shopService.stores();
    }

    @GetMapping("/stores/{userId}")
    public Map<String, Object> store(@PathVariable int userId) {
        return shopService.storeByUser(userId);
    }

    @PostMapping("/stores")
    public Map<String, Object> add(@RequestBody StoreRequest request) {
        return shopService.addStore(request);
    }

    @PutMapping("/stores/{id}")
    public Map<String, Object> rename(@PathVariable int id, @RequestBody StoreRequest request) {
        return shopService.renameStore(id, request);
    }
}
