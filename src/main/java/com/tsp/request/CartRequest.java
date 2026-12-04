package com.tsp.request;

public class CartRequest {
    private int user;
    private ProductReference product;

    public CartRequest() {}

    public int getUser() { return user; }
    public void setUser(int user) { this.user = user; }
    public ProductReference getProduct() { return product; }
    public void setProduct(ProductReference product) { this.product = product; }
}
