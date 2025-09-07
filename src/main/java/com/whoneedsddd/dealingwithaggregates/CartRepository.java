package com.whoneedsddd.dealingwithaggregates;


import java.util.UUID;

public interface CartRepository {
    Cart find(UUID cartId);
    void save(Cart cart);
}
