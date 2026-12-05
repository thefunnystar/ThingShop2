package com.tsp.service;

import com.tsp.entity.*;
import com.tsp.exception.ShopException;
import com.tsp.repository.*;
import com.tsp.request.*;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;


@Service
@Transactional
public class StoreService {
    private final StoreRepository stores;
    private final UserRepository users;
    private final ProductRepository products;

    public StoreService(StoreRepository stores, UserRepository users, ProductRepository products) {
        this.stores = stores;
        this.users = users;
        this.products = products;
    }

    public Map<String, Object> stores() {
        return success(stores.findAll(Sort.by("id")).stream()
                .map(store -> storeData(store)).toList());
    }

    public Map<String, Object> storeByUser(int userId) {
        requireUser(userId);
        Store store = stores.findByUser_Id(userId).orElse(null);
        if (store == null) throw new ShopException("Store not found", HttpStatus.NOT_FOUND);
        return success(storeData(store));
    }

    public Map<String, Object> addStore(StoreRequest request) {
        User user = requireUser(request.getUser());
        checkStoreName(request.getName());
        if (stores.findByUser_Id(user.getId()).orElse(null) != null) throw new ShopException("Store already exists", HttpStatus.CONFLICT);
        Store store = new Store();
        store.setName(request.getName());
        store.setUser(user);
        stores.save(store);
        return success(storeData(store));
    }

    public Map<String, Object> renameStore(int id, StoreRequest request) {
        Store store = requireStore(id);
        checkStoreName(request.getName());
        store.setName(request.getName());
        return success(storeData(store));
    }

    private User requireUser(int id) {
        User user = users.findById(id).orElse(null);
        if (user == null) throw new ShopException("User not found", HttpStatus.NOT_FOUND);
        return user;
    }

    private Store requireStore(int id) {
        Store store = stores.findById(id).orElse(null);
        if (store == null) throw new ShopException("Store not found", HttpStatus.NOT_FOUND);
        return store;
    }

    private void checkStoreName(String name) {
        requireText(name, "Store name");
        if (name.length() > 100) throw new ShopException("Store name is too long");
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

    private Map<String,Object> productData(Product product) {
        Map<String,Object> data = identity(product.getId());
        data.put("title", product.getTitle());
        data.put("price", product.getPrice());
        data.put("imagePublicId", product.getImagePublicId());
        Map<String,Object> store = identity(product.getStore().getId());
        store.put("name", product.getStore().getName());
        store.put("user", product.getStore().getUser().getId());
        data.put("store", store);
        return data;
    }

    private List<Map<String,Object>> productList(List<Product> products) {
        List<Map<String,Object>> result = new ArrayList<>();
        for (Product product : products) result.add(productData(product));
        return result;
    }

    private Map<String,Object> storeData(Store store) {
        Map<String,Object> data = identity(store.getId());
        data.put("name", store.getName());
        data.put("user", store.getUser().getId());
        data.put("products", productList(products.findByStore_IdOrderByIdAsc(store.getId())));
        return data;
    }

    private Map<String,Object> success(Object data) {
        Map<String,Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", data);
        return response;
    }
}
