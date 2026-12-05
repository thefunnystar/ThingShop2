package com.tsp;

import com.tsp.controller.*;
import com.tsp.repository.*;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import com.tsp.entity.User;
import com.tsp.exception.ShopExceptionHandler;
import com.tsp.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ShopExceptionHandlerTests {
    private UserRepository users;
    private ProductRepository products;
    private StoreRepository stores;
    private CartRepository carts;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        products = mock(ProductRepository.class);
        stores = mock(StoreRepository.class);
        carts = mock(CartRepository.class);
        var encoder = new BCryptPasswordEncoder();
        var productService = new ProductService(products, stores, carts);
        var userService = new UserService(users, stores, products, carts, productService, encoder);
        mvc = MockMvcBuilders.standaloneSetup(new UserController(userService, new AuthService(users, encoder)),
                        new StoreController(new StoreService(stores, users, products)),
                        new ProductController(productService), new CartController(new CartService(carts, users, products)))
                .setControllerAdvice(new ShopExceptionHandler()).build();
    }

    @Test
    void missingRecordReturnsNotFound() throws Exception {
        error(mvc.perform(delete("/products/99")), 404, "Product not found");
    }

    @Test
    void duplicateAccountReturnsConflict() throws Exception {
        when(users.findByEmail("test@example.com")).thenReturn(Optional.of(new User()));
        error(mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"test@example.com","fullName":"Test","password":"password"}
                        """)), 409, "Account already registered!");
    }

    @Test
    void failedLoginReturnsUnauthorizedWithoutRevealingWhetherAccountExists() throws Exception {
        String body = """
                {"email":"test@example.com","password":"wrong"}
                """;
        error(mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(body)),
                401, "Password or email not correct!");
        User user = new User();
        user.setPassword(new BCryptPasswordEncoder().encode("correct"));
        when(users.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        error(mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(body)),
                401, "Password or email not correct!");
    }

    @Test
    void businessValidationRemainsBadRequest() throws Exception {
        error(mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content("{}")),
                400, "Email is required");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{broken", "null"})
    void missingOrMalformedJsonReturnsBadRequest(String body) throws Exception {
        error(mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(body)),
                400, "Invalid request body, parameters or ID.");
    }

    @Test
    void nonNumericIdReturnsBadRequest() throws Exception {
        error(mvc.perform(delete("/users/invalid")), 400, "Invalid request body, parameters or ID.");
    }

    @Test
    void invalidFormPriceReturnsBadRequest() throws Exception {
        error(mvc.perform(post("/products").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("store", "1").param("title", "Product").param("price", "invalid")),
                400, "Invalid request body, parameters or ID.");
        verifyNoInteractions(users, products, stores, carts);
    }

    @Test
    void unsupportedMethodKeepsAllowHeader() throws Exception {
        error(mvc.perform(put("/users")), 405, "Method Not Allowed")
                .andExpect(header().string("Allow", containsString("GET")));
    }

    @Test
    void unsupportedMediaTypeRemains415() throws Exception {
        error(mvc.perform(post("/products").contentType(MediaType.TEXT_PLAIN).content("invalid")),
                415, "Unsupported Media Type");
    }

    @Test
    void unknownRouteRemains404() throws Exception {
        error(mvc.perform(get("/missing-route")), 404, "Not Found");
    }

    @Test
    void databaseConstraintReturnsConflictWithoutDatabaseDetails() throws Exception {
        when(products.findAll(Sort.by("id"))).thenThrow(new DataIntegrityViolationException("private SQL constraint details"));
        error(mvc.perform(get("/products")), 409, "The request conflicts with existing data.")
                .andExpect(content().string(not(containsString("private SQL"))));
    }

    @Test
    void unexpectedFailureReturnsGeneric500() throws Exception {
        when(products.findAll(Sort.by("id"))).thenThrow(new IllegalStateException("private server details"));
        error(mvc.perform(get("/products")), 500, "An unexpected error occurred.")
                .andExpect(content().string(not(containsString("private server"))));
    }

    private ResultActions error(ResultActions result, int statusCode, String message) throws Exception {
        return result.andExpect(status().is(statusCode))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(statusCode))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.timeStamp").isNumber());
    }
}
