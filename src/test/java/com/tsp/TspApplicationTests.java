package com.tsp;

import com.tsp.controller.UserController;
import com.tsp.controller.ProductController;
import com.tsp.controller.StoreController;
import com.tsp.controller.CartController;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.tsp.entity.User;
import com.tsp.repository.*;
import com.tsp.request.*;
import com.tsp.service.*;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TspApplicationTests {
    @Autowired private UserService userService;
    @Autowired private AuthService authService;
    @Autowired private StoreService storeService;
    @Autowired private ProductService productService;
    @Autowired private CartService cartService;
    @Autowired private UserRepository users;
    @Autowired private StoreRepository stores;
    @Autowired private ProductRepository products;
    @Autowired private CartRepository carts;
    @Autowired private BCryptPasswordEncoder encoder;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transactionManager;

    @Test
    void ownerDeletionRollsBackWithTheEnclosingTransaction() {
        int ownerId = register("owner@example.com");
        int shopperId = register("shopper@example.com");
        int storeId = createStore(ownerId);
        int productId = createProduct(storeId);
        cartService.addToCart(cartRequest(shopperId, productId));
        var transaction = new TransactionTemplate(transactionManager);
        assertThrows(IllegalStateException.class, () -> transaction.executeWithoutResult(status -> {
            userService.deleteUser(ownerId);
            jdbc.queryForObject("select count(*) from products", Integer.class);
            throw new IllegalStateException("Abort deletion");
        }));
        assertTrue(users.existsById(ownerId));
        assertTrue(stores.existsById(storeId));
        assertTrue(products.existsById(productId));
        assertEquals(1, cartProducts(shopperId).size());
    }

    @Test
    void responsesKeepTheExistingJsonContract() throws Exception {
        int userId = register("owner@example.com");
        int storeId = createStore(userId);
        int productId = createProduct(storeId);
        var mvc = MockMvcBuilders.standaloneSetup(
                new UserController(userService, authService),
                new ProductController(productService),
                new StoreController(storeService),
                new CartController(cartService)).build();
        mvc.perform(get("/users"))
                .andExpect(content().json(
                        "{\"success\":true,\"data\":[{\"id\":" + userId + ",\"_id\":" + userId
                                + ",\"email\":\"owner@example.com\",\"fullName\":\"Test User\"}]}",
                        JsonCompareMode.STRICT));
        mvc.perform(get("/cart/" + userId))
                .andExpect(content().json(
                        "{\"data\":{\"user\":" + userId + ",\"products\":[]}}",
                        JsonCompareMode.STRICT));
        cartService.addToCart(cartRequest(userId, productId));
        mvc.perform(get("/cart/" + userId))
                .andExpect(jsonPath("$.success").doesNotExist())
                .andExpect(jsonPath("$.data._id").isNumber())
                .andExpect(jsonPath("$.data.products[0]._id").value(productId))
                .andExpect(jsonPath("$.data.products[0].store._id").value(storeId));
        mvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"owner@example.com\",\"password\":\"password\"}"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.token").value("user_found"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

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
        assertEquals(id, data(authService.login(login)).get("id"));
        Map<?, ?> listed = (Map<?, ?>) ((List<?>) userService.users().get("data")).getFirst();
        assertEquals(saved.getEmail(), listed.get("email"));
        assertFalse(listed.containsKey("password"));
    }

    @Test
    void storeRenameAndProductLookupPersistAcrossTransactions() {
        int userId = register("owner@example.com");
        int storeId = createStore(userId);
        StoreRequest rename = new StoreRequest();
        rename.setName("Renamed");
        storeService.renameStore(storeId, rename);
        assertEquals("Renamed", stores.findByUser_Id(userId).orElseThrow().getName());
        int productId = createProduct(storeId);
        assertEquals(productId, products.findByStore_IdOrderByIdAsc(storeId).getFirst().getId());
        assertEquals(1, ((List<?>) productService.productsByStore(storeId).get("data")).size());
    }

    @Test
    void cartRetainsDuplicatesAndSupportsRemovalAndClear() {
        int userId = register("owner@example.com");
        int productId = createProduct(createStore(userId));
        CartRequest request = cartRequest(userId, productId);
        cartService.addToCart(request);
        cartService.addToCart(request);
        assertEquals(2, cartProducts(userId).size());
        cartService.removeFromCart(request);
        assertTrue(cartProducts(userId).isEmpty());
        cartService.addToCart(request);
        cartService.clearCart(userId);
        assertTrue(cartProducts(userId).isEmpty());
    }

    @Test
    void deletingProductRemovesAllCartMemberships() {
        int userId = register("owner@example.com");
        int productId = createProduct(createStore(userId));
        cartService.addToCart(cartRequest(userId, productId));
        cartService.addToCart(cartRequest(userId, productId));
        productService.deleteProduct(productId);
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
        cartService.addToCart(cartRequest(ownerId, productId));
        cartService.addToCart(cartRequest(shopperId, productId));
        cartService.addToCart(cartRequest(shopperId, productId));
        userService.deleteUser(ownerId);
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
        return (int) data(userService.register(request)).get("id");
    }

    private int createStore(int userId) {
        StoreRequest request = new StoreRequest();
        request.setUser(userId);
        request.setName("Test Store");
        return (int) data(storeService.addStore(request)).get("id");
    }

    private int createProduct(int storeId) {
        ProductRequest request = new ProductRequest();
        request.setStore(storeId);
        request.setTitle("Test Product");
        request.setPrice(new BigDecimal("12.34"));
        return (int) data(productService.addProduct(request)).get("id");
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
        return (List<?>) data(cartService.cart(userId)).get("products");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> data(Map<String, Object> response) {
        return (Map<String, Object>) response.get("data");
    }
}
