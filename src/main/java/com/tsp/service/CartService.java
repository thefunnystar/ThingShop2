package com.tsp.service;

import com.tsp.entity.*;
import com.tsp.exception.ShopException;
import com.tsp.repository.*;
import com.tsp.request.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;


@Service
@Transactional
public class CartService {
    private final CartRepository carts;
    private final UserRepository users;
    private final ProductRepository products;

    public CartService(CartRepository carts, UserRepository users, ProductRepository products) {
        this.carts = carts;
        this.users = users;
        this.products = products;
    }

    public Map<String, Object> addToCart(CartRequest request) {
        User user = requireUser(request.getUser());
        Product product = requireProduct(productId(request));
        Cart cart = carts.findByUser_Id(user.getId()).orElse(null);
        if (cart == null) {
            cart = new Cart();
            cart.setUser(user);
            cart.setProducts(new ArrayList<>());
            carts.save(cart);
        }
        cart.addProduct(product);
        return success(cartData(user.getId(), cart));
    }

    public Map<String, Object> removeFromCart(CartRequest request) {
        User user = requireUser(request.getUser());
        int productId = productId(request);
        Cart cart = carts.findByUser_Id(user.getId()).orElse(null);
        if (cart != null) {
            List<Product> products = cart.getProducts();
            for (int i = products.size() - 1; i >= 0; i--) {
                if (products.get(i).getId() == productId) products.remove(i);
            }
        }
        return success(cartData(user.getId(), cart));
    }

    public Map<String, Object> cart(int userId) {
        requireUser(userId);
        Map<String, Object> response = new HashMap<>();
        response.put("data", cartData(userId, carts.findByUser_Id(userId).orElse(null)));
        return response;
    }

    public Map<String, Object> clearCart(int userId) {
        requireUser(userId);
        Cart cart = carts.findByUser_Id(userId).orElse(null);
        if (cart != null) cart.getProducts().clear();
        Map<String, Object> response = new HashMap<>();
        response.put("data", cartData(userId, cart));
        return response;
    }

    private int productId(CartRequest request) {
        if (request.getProduct() == null || request.getProduct().get_id() <= 0)
            throw new ShopException("Send product with a valid _id");
        return request.getProduct().get_id();
    }

    private User requireUser(int id) {
        User user = users.findById(id).orElse(null);
        if (user == null) throw new ShopException("User not found", HttpStatus.NOT_FOUND);
        return user;
    }

    private Product requireProduct(int id) {
        Product product = products.findById(id).orElse(null);
        if (product == null) throw new ShopException("Product not found", HttpStatus.NOT_FOUND);
        return product;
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

    private Map<String,Object> cartData(int userId, Cart cart) {
        Map<String,Object> data = new HashMap<>();
        data.put("user", userId);
        if (cart == null) data.put("products", new ArrayList<>());
        else {
            data.put("id", cart.getId());
            data.put("_id", cart.getId());
            data.put("products", productList(cart.getProducts()));
        }
        return data;
    }

    private Map<String,Object> success(Object data) {
        Map<String,Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", data);
        return response;
    }
}
