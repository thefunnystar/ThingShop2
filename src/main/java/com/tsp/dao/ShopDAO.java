package com.tsp.dao;

import com.tsp.entity.*;
import java.util.List;
public interface ShopDAO {
    User findUser(int id);
    User findUserByEmail(String email);
    List<User> findUsers();
    Store findStore(int id);
    Store findStoreByUser(int userId);
    List<Store> findStores();
    Product findProduct(int id);
    List<Product> findProducts();
    List<Product> findProductsByStore(int storeId);
    Cart findCartByUser(int userId);
    List<Cart> findCarts();
    void save(User user);
    void save(Store store);
    void save(Product product);
    void save(Cart cart);
    void delete(User user);
    void delete(Store store);
    void delete(Product product);
    void delete(Cart cart);
}
