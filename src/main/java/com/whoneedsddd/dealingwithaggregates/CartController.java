package com.whoneedsddd.dealingwithaggregates;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping("/carts")
    public ResponseEntity<ResourceCreatedResponse> createCart() {
        try {
            final UUID cartId = cartService.createCart();
            ResourceCreatedResponse resourceCreatedResponse = new ResourceCreatedResponse(cartId);
            return ResponseEntity.ok(resourceCreatedResponse);
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println(e.getMessage());
            return ResponseEntity.status(500).build();
        }
    }

    @PostMapping("/carts/{cartId}/items")
    public ResponseEntity<?> addItemToCart(@PathVariable(name = "cartId") UUID cartId, @RequestBody CartAddItemRequest item) {
        try {
            final UUID itemId = cartService.addItemToCart(cartId, item);
            return ResponseEntity.ok(new ResourceCreatedResponse(itemId));
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println(e.getMessage());
            return ResponseEntity.status(500).build();
        }
    }

    @GetMapping("/carts/{cartId}")
    public ResponseEntity<CartResponse> getCart(@PathVariable(name = "cartId") UUID cartId) {
        try {
            final CartResponse cart = cartService.getCart(cartId);
            return ResponseEntity.ok(cart);
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println(e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/carts/{cartId}/items/{itemId}")
    public ResponseEntity<?> removeItemFromCart(@PathVariable(name = "cartId") UUID cartId, @PathVariable(name = "itemId") UUID itemId) {
        try {
            cartService.removeItemFromCart(cartId, itemId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }

    @PutMapping("/carts/{cartId}/items/{itemId}")
    public ResponseEntity<?> updateItemInCart(@PathVariable(name = "cartId") UUID cartId, @PathVariable(name = "itemId") UUID itemId, @RequestBody ChangeNumberOfItemRequest request) {
        try {
            cartService.updateItemInCart(cartId, itemId, request);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println(e.getMessage());
            return ResponseEntity.status(500).build();
        }
    }
    @PutMapping("/carts/{cartId}/items")
    public ResponseEntity<?> updateItems(@PathVariable(name = "cartId") UUID cartId, @RequestBody List<ChangeNumberOfItemRequest> requests) {
        try {
            cartService.updateItemsInCart(cartId, requests);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println(e.getMessage());
            return ResponseEntity.status(500).build();
        }
    }

    public record ResourceCreatedResponse(UUID id) {
    }

}
