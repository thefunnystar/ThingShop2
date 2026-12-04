package com.tsp.repository;

import com.tsp.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Integer> {
    List<Product> findByStore_IdOrderByIdAsc(int storeId);
}
