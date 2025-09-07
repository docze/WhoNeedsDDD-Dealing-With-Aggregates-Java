package com.whoneedsddd.dealingwithaggregates;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class CartService {

    private final CartRepository repository;

    public CartService(CartRepository repository) {
        this.repository = repository;
    }

    public UUID createCart() {
        UUID cartId = UUID.randomUUID();
        Cart cart = new Cart(cartId);
        repository.save(cart);
        return cartId;
    }

    public UUID addItemToCart(UUID cartId, CartAddItemRequest req) {
        Cart cart = repository.find(cartId);
        UUID itemId = UUID.randomUUID();
        CartItem newItem = new CartItem(itemId, req.productCode(), req.price(), req.currency(), req.qty());
        cart.addItem(newItem);
        repository.save(cart);
        return itemId;
    }

    public CartResponse getCart(UUID cartId) {
        Cart cart = repository.find(cartId);
        List<CartItemResponse> items = cart.getItems().stream()
                .map(i -> new CartItemResponse(i.getId(), i.getProductCode(), i.getPrice(), i.getCurrency(), i.getQty()))
                .toList();
        return new CartResponse(cart.getId(), cart.getCreatedAt(), cart.getNumberOfItems(), cart.getVersion(), items);
    }

    public void removeItemFromCart(UUID cartId, UUID itemId) {
        Cart cart = repository.find(cartId);
        cart.removeItem(itemId);
        repository.save(cart);
    }

    public void updateItemInCart(UUID cartId, UUID itemId, ChangeNumberOfItemRequest req) {
        Cart cart = repository.find(cartId);
        cart.changeItemQty(itemId, req.qty());
        repository.save(cart);
    }

    public void updateItemsInCart(UUID cartId, List<ChangeNumberOfItemRequest> requests) {
        Cart cart = repository.find(cartId);
        for (ChangeNumberOfItemRequest r : requests) {
            cart.changeItemQty(r.itemId(), r.qty());
        }
        repository.save(cart);
    }
}
