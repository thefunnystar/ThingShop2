package com.tsp.controller;

import com.tsp.request.*;
import com.tsp.service.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class StoreController {
    private final StoreService service;

    public StoreController(StoreService service) {
        this.service = service;
    }

    @GetMapping("/stores")
    public Map<String, Object> stores() {
        return service.stores();
    }

    @GetMapping("/stores/{userId}")
    public Map<String, Object> store(@PathVariable int userId) {
        return service.storeByUser(userId);
    }

    @PostMapping("/stores")
    public Map<String, Object> add(@RequestBody StoreRequest request) {
        return service.addStore(request);
    }

    @PutMapping("/stores/{id}")
    public Map<String, Object> rename(@PathVariable int id, @RequestBody StoreRequest request) {
        return service.renameStore(id, request);
    }
}
