package com.whoneedsddd.dealingwithaggregates;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Cart {

    private final UUID id;
    private final OffsetDateTime createdAt;
    private int numberOfItems;
    private int version;
    private final List<CartItem> items;

    public Cart(UUID id) {
        this.id = Objects.requireNonNull(id);
        this.createdAt = OffsetDateTime.now();
        this.numberOfItems = 0;
        this.version = 1;
        this.items = new ArrayList<>();
    }


    public Cart(UUID id, OffsetDateTime createdAt, int numberOfItems, int version) {
        this.id = Objects.requireNonNull(id);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.numberOfItems = numberOfItems;
        this.version = version;
        this.items = new ArrayList<>();
    }

    public Cart(UUID id, OffsetDateTime createdAt, int numberOfItems, int version, List<CartItem> items) {
        this.id = id;
        this.createdAt = createdAt;
        this.numberOfItems = numberOfItems;
        this.version = version;
        this.items = items;
        items.stream()
                .map(CartItem::getQty)
                .reduce(Integer::sum)
                .ifPresent(total -> this.numberOfItems = total);
    }

    public UUID getId() {
        return id;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public int getNumberOfItems() {
        return numberOfItems;
    }

    public int getVersion() {
        return version;
    }

    public List<CartItem> getItems() {
        return List.copyOf(items);
    }

    public void addItem(CartItem item) {
        ensureSameCurrency(item);
        items.add(item);
        numberOfItems += item.getQty();
    }

    public void removeItem(UUID itemId) {
        CartItem toRemove = items.stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        items.remove(toRemove);
        numberOfItems -= toRemove.getQty();
    }

    public void changeItemQty(UUID itemId, int newQty) {
        CartItem item = items.stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        int diff = newQty - item.getQty();
        item.changeQty(newQty);
        numberOfItems += diff;
    }

    private void ensureSameCurrency(CartItem item) {
        if (!items.isEmpty()) {
            String currency = items.get(0).getCurrency();
            if (!currency.equals(item.getCurrency())) {
                throw new IllegalStateException("All items in the cart must have the same currency");
            }
        }
    }
}
