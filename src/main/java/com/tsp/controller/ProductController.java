package com.tsp.controller;

import com.tsp.request.*;
import com.tsp.service.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping("/products")
    public Map<String, Object> products() {
        return service.products();
    }

    @GetMapping("/products/{storeId}")
    public Map<String, Object> products(@PathVariable int storeId) {
        return service.productsByStore(storeId);
    }

    // "consumes" tells Spring to use this method when product details are sent as JSON.
    @PostMapping(value = "/products", consumes = "application/json")
    public Map<String, Object> add(@RequestBody ProductRequest request) {
        return service.addProduct(request);
    }

    // "consumes" tells Spring to use this method when product details are sent through a form.
    @PostMapping(value = "/products", consumes = {"multipart/form-data", "application/x-www-form-urlencoded"})
    public Map<String, Object> addForm(@ModelAttribute ProductRequest request) {
        return service.addProduct(request);
    }

    @DeleteMapping("/products/{id}")
    public Map<String, Object> delete(@PathVariable int id) {
        return service.deleteProduct(id);
    }
}
