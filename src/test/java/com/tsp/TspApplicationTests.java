package com.tsp;

import com.tsp.entity.User;
import com.tsp.repository.*;
import com.tsp.request.*;
import com.tsp.service.ShopService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TspApplicationTests {
    @Autowired private ShopService shop;
    @Autowired private UserRepository users;
    @Autowired private StoreRepository stores;
    @Autowired private ProductRepository products;
    @Autowired private CartRepository carts;
    @Autowired private BCryptPasswordEncoder encoder;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        for (String table : List.of("cart_products", "carts", "products", "stores", "app_users")) {
            jdbc.update("delete from " + table);
        }
    }

    @Test
    void registrationPersistsHashAndSupportsLogin() {
        int id = register("owner@example.com");
        User saved = users.findByEmail("owner@example.com").orElseThrow();
        assertEquals(id, saved.getId());
        assertEquals(60, saved.getPassword().length());
        assertTrue(encoder.matches("password", saved.getPassword()));
        User login = new User();
        login.setEmail(saved.getEmail());
        login.setPassword("password");
        assertEquals(id, data(shop.login(login)).get("id"));
        Map<?, ?> listed = (Map<?, ?>) ((List<?>) shop.users().get("data")).getFirst();
        assertFalse(listed.containsKey("password"));
    }

    @Test
    void storeRenameAndProductLookupPersistAcrossTransactions() {
        int userId = register("owner@example.com");
        int storeId = createStore(userId);
        StoreRequest rename = new StoreRequest();
        rename.setName("Renamed");
        shop.renameStore(storeId, rename);
        assertEquals("Renamed", stores.findByUser_Id(userId).orElseThrow().getName());
        int productId = createProduct(storeId);
        assertEquals(productId, products.findByStore_IdOrderByIdAsc(storeId).getFirst().getId());
        assertEquals(1, ((List<?>) shop.productsByStore(storeId).get("data")).size());
    }

    @Test
    void cartRetainsDuplicatesAndSupportsRemovalAndClear() {
        int userId = register("owner@example.com");
        int productId = createProduct(createStore(userId));
        CartRequest request = cartRequest(userId, productId);
        shop.addToCart(request);
        shop.addToCart(request);
        assertEquals(2, cartProducts(userId).size());
        shop.removeFromCart(request);
        assertTrue(cartProducts(userId).isEmpty());
        shop.addToCart(request);
        shop.clearCart(userId);
        assertTrue(cartProducts(userId).isEmpty());
    }

    @Test
    void deletingProductRemovesAllCartMemberships() {
        int userId = register("owner@example.com");
        int productId = createProduct(createStore(userId));
        shop.addToCart(cartRequest(userId, productId));
        shop.addToCart(cartRequest(userId, productId));
        shop.deleteProduct(productId);
        assertFalse(products.existsById(productId));
        assertTrue(cartProducts(userId).isEmpty());
        assertTrue(users.existsById(userId));
    }

    @Test
    void deletingOwnerRemovesStoreProductsAndReferencesFromOtherCarts() {
        int ownerId = register("owner@example.com");
        int shopperId = register("shopper@example.com");
        int storeId = createStore(ownerId);
        int productId = createProduct(storeId);
        shop.addToCart(cartRequest(ownerId, productId));
        shop.addToCart(cartRequest(shopperId, productId));
        shop.addToCart(cartRequest(shopperId, productId));
        shop.deleteUser(ownerId);
        assertFalse(users.existsById(ownerId));
        assertFalse(stores.existsById(storeId));
        assertFalse(products.existsById(productId));
        assertTrue(carts.findByUser_Id(ownerId).isEmpty());
        assertTrue(cartProducts(shopperId).isEmpty());
        assertTrue(users.existsById(shopperId));
    }

    private int register(String email) {
        User request = new User();
        request.setEmail(email);
        request.setFullName("Test User");
        request.setPassword("password");
        Map<String, Object> result = data(shop.register(request));
        assertFalse(result.containsKey("password"));
        return (int) result.get("id");
    }

    private int createStore(int userId) {
        StoreRequest request = new StoreRequest();
        request.setUser(userId);
        request.setName("Test Store");
        return (int) data(shop.addStore(request)).get("id");
    }

    private int createProduct(int storeId) {
        ProductRequest request = new ProductRequest();
        request.setStore(storeId);
        request.setTitle("Test Product");
        request.setPrice(new BigDecimal("12.34"));
        return (int) data(shop.addProduct(request)).get("id");
    }

    private CartRequest cartRequest(int userId, int productId) {
        ProductReference product = new ProductReference();
        product.set_id(productId);
        CartRequest request = new CartRequest();
        request.setUser(userId);
        request.setProduct(product);
        return request;
    }

    private List<?> cartProducts(int userId) {
        return (List<?>) data(shop.cart(userId)).get("products");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> data(Map<String, Object> response) {
        return (Map<String, Object>) response.get("data");
    }

}
