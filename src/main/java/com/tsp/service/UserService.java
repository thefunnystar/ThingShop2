package com.tsp.service;

import com.tsp.entity.*;
import com.tsp.exception.ShopException;
import com.tsp.repository.*;
import com.tsp.request.*;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.nio.charset.StandardCharsets;


@Service
@Transactional
public class UserService {
    private final UserRepository users;
    private final StoreRepository stores;
    private final ProductRepository products;
    private final CartRepository carts;
    private final ProductService productService;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserService(UserRepository users, StoreRepository stores, ProductRepository products, CartRepository carts, ProductService productService, BCryptPasswordEncoder passwordEncoder) {
        this.users = users;
        this.stores = stores;
        this.products = products;
        this.carts = carts;
        this.productService = productService;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, Object> users() {
        return success(users.findAll(Sort.by("id")).stream().map(this::userData).toList());
    }

    public Map<String, Object> register(User request) {
        requireText(request.getEmail(), "Email");
        requireText(request.getFullName(), "Full name");
        requireText(request.getPassword(), "Password");
        if (request.getEmail().length() > 254 || request.getFullName().length() > 100)
            throw new ShopException("Email or name is too long");
        if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ShopException("Password must be at most 72 UTF-8 bytes for BCrypt");
        if (users.findByEmail(request.getEmail()).orElse(null) != null)
            throw new ShopException("Account already registered!", HttpStatus.CONFLICT);
        User user = new User();
        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        users.save(user);
        return success(userData(user));
    }

    public Map<String, Object> deleteUser(int id) {
        User user = requireUser(id);
        Cart cart = carts.findByUser_Id(id).orElse(null);
        if (cart != null) carts.delete(cart);
        Store store = stores.findByUser_Id(id).orElse(null);
        if (store != null) {
            for (Product product : products.findByStore_IdOrderByIdAsc(store.getId())) productService.removeProduct(product);
            stores.delete(store);
        }
        users.delete(user);
        return message("deleted");
    }

    private User requireUser(int id) {
        User user = users.findById(id).orElse(null);
        if (user == null) throw new ShopException("User not found", HttpStatus.NOT_FOUND);
        return user;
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

    private Map<String,Object> message(String message) {
        Map<String,Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        return response;
    }
}
