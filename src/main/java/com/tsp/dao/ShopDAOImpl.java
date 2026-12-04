package com.tsp.dao;

import com.tsp.entity.*;
import com.tsp.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class ShopDAOImpl implements ShopDAO {
    private final UserRepository users;
    private final StoreRepository stores;
    private final ProductRepository products;
    private final CartRepository carts;

    public ShopDAOImpl(UserRepository users, StoreRepository stores,
                       ProductRepository products, CartRepository carts) {
        this.users = users;
        this.stores = stores;
        this.products = products;
        this.carts = carts;
    }

    @Override public User findUser(int id) { return users.findById(id).orElse(null); }
    @Override public User findUserByEmail(String email) { return users.findByEmail(email).orElse(null); }
    @Override public List<User> findUsers() { return users.findAll(Sort.by("id")); }
    @Override public Store findStore(int id) { return stores.findById(id).orElse(null); }
    @Override public Store findStoreByUser(int userId) { return stores.findByUser_Id(userId).orElse(null); }
    @Override public List<Store> findStores() { return stores.findAll(Sort.by("id")); }
    @Override public Product findProduct(int id) { return products.findById(id).orElse(null); }
    @Override public List<Product> findProducts() { return products.findAll(Sort.by("id")); }
    @Override public List<Product> findProductsByStore(int storeId) {
        return products.findByStore_IdOrderByIdAsc(storeId);
    }
    @Override public Cart findCartByUser(int userId) { return carts.findByUser_Id(userId).orElse(null); }
    @Override public List<Cart> findCarts() { return carts.findAll(); }
    @Override public void save(User user) { users.save(user); }
    @Override public void save(Store store) { stores.save(store); }
    @Override public void save(Product product) { products.save(product); }
    @Override public void save(Cart cart) { carts.save(cart); }
    @Override public void delete(User user) { users.delete(user); }
    @Override public void delete(Store store) { stores.delete(store); }
    @Override public void delete(Cart cart) { carts.delete(cart); }
    @Override public void delete(Product product) {
        // Write cart membership changes before deleting the referenced product.
        carts.flush();
        products.delete(product);
    }
}
