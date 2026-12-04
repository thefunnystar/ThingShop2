package com.tsp.service;

import com.tsp.entity.User;
import com.tsp.request.*;
import java.util.Map;

public interface ShopService {
    Map<String,Object> users();
    Map<String,Object> register(User request);
    Map<String,Object> login(User request);
    Map<String,Object> deleteUser(int id);
    Map<String,Object> products();
    Map<String,Object> productsByStore(int storeId);
    Map<String,Object> addProduct(ProductRequest request);
    Map<String,Object> deleteProduct(int id);
    Map<String,Object> stores();
    Map<String,Object> storeByUser(int userId);
    Map<String,Object> addStore(StoreRequest request);
    Map<String,Object> renameStore(int id, StoreRequest request);
    Map<String,Object> addToCart(CartRequest request);
    Map<String,Object> removeFromCart(CartRequest request);
    Map<String,Object> cart(int userId);
    Map<String,Object> clearCart(int userId);
}
