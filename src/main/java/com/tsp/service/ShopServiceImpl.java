package com.tsp.service;

import com.tsp.dao.ShopDAO;
import com.tsp.entity.*;
import com.tsp.exception.ShopException;
import com.tsp.request.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;

@Service
@Transactional
public class ShopServiceImpl implements ShopService {
    private ShopDAO shopDAO;
    private BCryptPasswordEncoder passwordEncoder;
    @Autowired
    public ShopServiceImpl(ShopDAO shopDAO, BCryptPasswordEncoder passwordEncoder) {
        this.shopDAO = shopDAO;
        this.passwordEncoder = passwordEncoder;
    }

    @Override public Map<String,Object> users() {
        List<Map<String,Object>> users = new ArrayList<>();
        for (User user : shopDAO.findUsers()) users.add(userData(user));
        return success(users);
    }
    @Override public Map<String,Object> register(User request) {
        requireText(request.getEmail(), "Email");
        requireText(request.getFullName(), "Full name");
        requireText(request.getPassword(), "Password");
        if (request.getEmail().length() > 254 || request.getFullName().length() > 100)
            throw new ShopException("Email or name is too long");
        if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ShopException("Password must be at most 72 UTF-8 bytes for BCrypt");
        if (shopDAO.findUserByEmail(request.getEmail()) != null)
            throw new ShopException("Account already registered!", HttpStatus.CONFLICT);
        User user = new User();
        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        shopDAO.save(user);
        return success(userData(user));
    }
    @Override public Map<String,Object> login(User request) {
        requireText(request.getEmail(), "Email");
        requireText(request.getPassword(), "Password");
        User user = shopDAO.findUserByEmail(request.getEmail());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword()))
            throw new ShopException("Password or email not correct!", HttpStatus.UNAUTHORIZED);
        Map<String,Object> result = success(userData(user));
        // Compatibility label only: this is NOT a security token.
        result.put("token", "user_found");
        return result;
    }
    @Override public Map<String,Object> deleteUser(int id) {
        User user = requireUser(id);
        Cart cart = shopDAO.findCartByUser(id);
        if (cart != null) shopDAO.delete(cart);
        Store store = shopDAO.findStoreByUser(id);
        if (store != null) {
            for (Product product : shopDAO.findProductsByStore(store.getId())) removeProduct(product);
            shopDAO.delete(store);
        }
        shopDAO.delete(user);
        return message("deleted");
    }
    @Override public Map<String,Object> products() {
        return success(productList(shopDAO.findProducts()));
    }
    @Override public Map<String,Object> productsByStore(int storeId) {
        return success(productList(shopDAO.findProductsByStore(storeId)));
    }
    @Override public Map<String,Object> addProduct(ProductRequest request) {
        Store store = requireStore(request.getStore());
        requireText(request.getTitle(), "Title");
        if (request.getTitle().length() > 100) throw new ShopException("Title is too long");
        if (request.getPrice() == null || request.getPrice().signum() < 0)
            throw new ShopException("Price must be zero or greater");
        if (request.getPrice().scale() > 2 || request.getPrice().compareTo(new java.math.BigDecimal("9999999999.99")) > 0)
            throw new ShopException("Price must fit 10 integer digits and 2 decimal places");
        if (request.getImagePublicId() != null && request.getImagePublicId().length() > 1000)
            throw new ShopException("Image public ID is too long");
        List<Product> products = shopDAO.findProductsByStore(store.getId());
        if (products.size() >= 6) throw new ShopException("6 Products already found", HttpStatus.CONFLICT);
        for (Product product : products) {
            if (product.getTitle().equals(request.getTitle())) throw new ShopException("Product already exists", HttpStatus.CONFLICT);
        }
        Product product = new Product();
        product.setTitle(request.getTitle());
        product.setPrice(request.getPrice());
        product.setImagePublicId(request.getImagePublicId());
        product.setStore(store);
        shopDAO.save(product);
        return success(productData(product));
    }
    @Override public Map<String,Object> deleteProduct(int id) {
        removeProduct(requireProduct(id));
        return message("done");
    }
    private void removeProduct(Product product) {
        for (Cart cart : shopDAO.findCarts()) {
            List<Product> products = cart.getProducts();
            for (int i = products.size() - 1; i >= 0; i--) {
                if (products.get(i).getId() == product.getId()) products.remove(i);
            }
        }
        shopDAO.delete(product);
    }
    @Override public Map<String,Object> stores() {
        List<Map<String,Object>> stores = new ArrayList<>();
        for (Store store : shopDAO.findStores()) stores.add(storeData(store));
        return success(stores);
    }
    @Override public Map<String,Object> storeByUser(int userId) {
        requireUser(userId);
        Store store = shopDAO.findStoreByUser(userId);
        if (store == null) throw new ShopException("Store not found", HttpStatus.NOT_FOUND);
        return success(storeData(store));
    }
    @Override public Map<String,Object> addStore(StoreRequest request) {
        User user = requireUser(request.getUser());
        checkStoreName(request.getName());
        if (shopDAO.findStoreByUser(user.getId()) != null) throw new ShopException("Store already exists", HttpStatus.CONFLICT);
        Store store = new Store();
        store.setName(request.getName());
        store.setUser(user);
        shopDAO.save(store);
        return success(storeData(store));
    }
    @Override public Map<String,Object> renameStore(int id, StoreRequest request) {
        Store store = requireStore(id);
        checkStoreName(request.getName());
        store.setName(request.getName());
        // A managed entity is updated when this transaction commits.
        return success(storeData(store));
    }
    @Override public Map<String,Object> addToCart(CartRequest request) {
        User user = requireUser(request.getUser());
        Product product = requireProduct(productId(request));
        Cart cart = shopDAO.findCartByUser(user.getId());
        if (cart == null) {
            cart = new Cart();
            cart.setUser(user);
            cart.setProducts(new ArrayList<>());
            shopDAO.save(cart);
        }
        // Like the original server, repeated additions append repeated products.
        cart.addProduct(product);
        return success(cartData(user.getId(), cart));
    }
    @Override public Map<String,Object> removeFromCart(CartRequest request) {
        User user = requireUser(request.getUser());
        int productId = productId(request);
        Cart cart = shopDAO.findCartByUser(user.getId());
        if (cart != null) {
            List<Product> products = cart.getProducts();
            for (int i = products.size() - 1; i >= 0; i--) {
                if (products.get(i).getId() == productId) products.remove(i);
            }
        }
        return success(cartData(user.getId(), cart));
    }
    @Override public Map<String,Object> cart(int userId) {
        requireUser(userId);
        Map<String,Object> response = new HashMap<>();
        response.put("data", cartData(userId, shopDAO.findCartByUser(userId)));
        return response;
    }
    @Override public Map<String,Object> clearCart(int userId) {
        requireUser(userId);
        Cart cart = shopDAO.findCartByUser(userId);
        if (cart != null) cart.getProducts().clear();
        Map<String,Object> response = new HashMap<>();
        response.put("data", cartData(userId, cart));
        return response;
    }
    private int productId(CartRequest request) {
        if (request.getProduct() == null || request.getProduct().get_id() <= 0)
            throw new ShopException("Send product with a valid _id");
        return request.getProduct().get_id();
    }
    private User requireUser(int id) {
        User user = shopDAO.findUser(id);
        if (user == null) throw new ShopException("User not found", HttpStatus.NOT_FOUND);
        return user;
    }
    private Store requireStore(int id) {
        Store store = shopDAO.findStore(id);
        if (store == null) throw new ShopException("Store not found", HttpStatus.NOT_FOUND);
        return store;
    }
    private Product requireProduct(int id) {
        Product product = shopDAO.findProduct(id);
        if (product == null) throw new ShopException("Product not found", HttpStatus.NOT_FOUND);
        return product;
    }
    private void requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) throw new ShopException(field + " is required");
    }
    private void checkStoreName(String name) {
        requireText(name, "Store name");
        if (name.length() > 100) throw new ShopException("Store name is too long");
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
        data.put("products", productList(shopDAO.findProductsByStore(store.getId())));
        return data;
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
    private Map<String,Object> message(String message) {
        Map<String,Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        return response;
    }
}
