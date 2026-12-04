package com.tsp.request;

import java.math.BigDecimal;

public class ProductRequest {
    private String title;
    private BigDecimal price;
    private String imagePublicId;
    private int store;

    public ProductRequest() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getImagePublicId() { return imagePublicId; }
    public void setImagePublicId(String imagePublicId) { this.imagePublicId = imagePublicId; }
    public int getStore() { return store; }
    public void setStore(int store) { this.store = store; }
}
