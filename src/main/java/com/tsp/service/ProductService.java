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
public class ProductService {
    private final ProductRepository products;
    private final StoreRepository stores;
    private final CartRepository carts;

    public ProductService(ProductRepository products, StoreRepository stores, CartRepository carts) {
        this.products = products;
        this.stores = stores;
        this.carts = carts;
    }

    public Map<String, Object> products() {
        return success(productList(products.findAll(Sort.by("id"))));
    }

    public Map<String, Object> productsByStore(int storeId) {
        return success(productList(products.findByStore_IdOrderByIdAsc(storeId)));
    }

    public Map<String, Object> addProduct(ProductRequest request) {
        Store store = requireStore(request.getStore());
        requireText(request.getTitle(), "Title");
        if (request.getTitle().length() > 100) throw new ShopException("Title is too long");
        if (request.getPrice() == null || request.getPrice().signum() < 0)
            throw new ShopException("Price must be zero or greater");
        if (request.getPrice().scale() > 2 || request.getPrice().compareTo(new java.math.BigDecimal("9999999999.99")) > 0)
            throw new ShopException("Price must fit 10 integer digits and 2 decimal places");
        if (request.getImagePublicId() != null && request.getImagePublicId().length() > 1000)
            throw new ShopException("Image public ID is too long");
        List<Product> storeProducts = products.findByStore_IdOrderByIdAsc(store.getId());
        if (storeProducts.size() >= 6) throw new ShopException("6 Products already found", HttpStatus.CONFLICT);
        for (Product product : storeProducts) {
            if (product.getTitle().equals(request.getTitle())) throw new ShopException("Product already exists", HttpStatus.CONFLICT);
        }
        Product product = new Product();
        product.setTitle(request.getTitle());
        product.setPrice(request.getPrice());
        product.setImagePublicId(request.getImagePublicId());
        product.setStore(store);
        products.save(product);
        return success(productData(product));
    }

    public Map<String, Object> deleteProduct(int id) {
        removeProduct(requireProduct(id));
        return message("done");
    }

    void removeProduct(Product product) {
        for (Cart cart : carts.findAll()) {
            List<Product> products = cart.getProducts();
            for (int i = products.size() - 1; i >= 0; i--) {
                if (products.get(i).getId() == product.getId()) products.remove(i);
            }
        }
        carts.flush();
        products.delete(product);
    }

    private Store requireStore(int id) {
        Store store = stores.findById(id).orElse(null);
        if (store == null) throw new ShopException("Store not found", HttpStatus.NOT_FOUND);
        return store;
    }

    private Product requireProduct(int id) {
        Product product = products.findById(id).orElse(null);
        if (product == null) throw new ShopException("Product not found", HttpStatus.NOT_FOUND);
        return product;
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
