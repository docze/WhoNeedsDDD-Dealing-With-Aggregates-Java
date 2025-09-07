package com.whoneedsddd.dealingwithaggregates;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public class CartItem {

    private final UUID id;
    private final String productCode;
    private final BigDecimal price;
    private final String currency;
    private int qty;

    public CartItem(UUID id, String productCode, BigDecimal price, String currency, int qty) {
        this.id = Objects.requireNonNull(id);
        this.productCode = Objects.requireNonNull(productCode);
        this.price = Objects.requireNonNull(price);
        this.currency = Objects.requireNonNull(currency);
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
        this.qty = qty;
    }

    public UUID getId() {
        return id;
    }

    public String getProductCode() {
        return productCode;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getCurrency() {
        return currency;
    }

    public int getQty() {
        return qty;
    }

    public void changeQty(int newQty) {
        if (newQty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
        this.qty = newQty;
    }
}
