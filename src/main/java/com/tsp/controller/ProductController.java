package com.tsp.controller;

import com.tsp.entity.User;
import com.tsp.request.*;
import com.tsp.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class ProductController {
    private ShopService shopService;
    @Autowired
    public ProductController(ShopService shopService) { this.shopService = shopService; }

    @GetMapping("/products") public Map<String,Object> products() { return shopService.products(); }
    @GetMapping("/products/{storeId}") public Map<String,Object> products(@PathVariable int storeId) { return shopService.productsByStore(storeId); }
    @PostMapping(value="/products", consumes="application/json")
    public Map<String,Object> add(@RequestBody ProductRequest request) { return shopService.addProduct(request); }
    // The original frontend sends text form fields, not image bytes.
    @PostMapping(value="/products", consumes={"multipart/form-data", "application/x-www-form-urlencoded"})
    public Map<String,Object> addForm(@ModelAttribute ProductRequest request) { return shopService.addProduct(request); }
    @DeleteMapping("/products/{id}") public Map<String,Object> delete(@PathVariable int id) { return shopService.deleteProduct(id); }
}
