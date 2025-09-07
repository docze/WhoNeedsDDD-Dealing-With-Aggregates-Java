package com.whoneedsddd.dealingwithaggregates;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CartServiceTest {

    private CartService service;
    private InMemoryCartRepository repo;

    @BeforeEach
    void setUp() {
        repo = new InMemoryCartRepository();
        service = new CartService(repo);
    }

    @Test
    void createCartCreatesAndSavesEmptyCart() {
        // given
        // when
        UUID cartId = service.createCart();

        // then
        Cart cart = repo.find(cartId);
        assertEquals(cartId, cart.getId());
        assertEquals(0, cart.getNumberOfItems());
        assertTrue(cart.getItems().isEmpty());
        assertNotNull(cart.getCreatedAt());
        assertEquals(1, cart.getVersion());
    }

    @Test
    void addItemIncrementsCounterAndPersists() {
        // given
        final UUID cartId = exitingCart();
        CartAddItemRequest req = new CartAddItemRequest("P1", new BigDecimal("10.00"), "PLN", 3);

        // when
        UUID itemId = service.addItemToCart(cartId, req);

        // then
        Cart cart = repo.find(cartId);
        assertEquals(3, cart.getNumberOfItems());
        assertEquals(1, cart.getItems().size());
        assertEquals(itemId, cart.getItems().get(0).getId());
        assertEquals("PLN", cart.getItems().get(0).getCurrency());
    }

    private UUID exitingCart() {
        UUID cartId = service.createCart();
        return cartId;
    }

    @Test
    void addItemWithDifferentCurrencyThrows() {
        // given
        final UUID cartId = exitingCart();
        service.addItemToCart(cartId, new CartAddItemRequest("P1", new BigDecimal("10.00"), "PLN", 1));
        CartAddItemRequest usd = new CartAddItemRequest("P2", new BigDecimal("5.00"), "USD", 1);

        // when
        assertThrows(IllegalStateException.class, () -> service.addItemToCart(cartId, usd));

        // then
        Cart cart = repo.find(cartId);
        assertEquals(1, cart.getNumberOfItems());
        assertEquals(1, cart.getItems().size());
        assertEquals("PLN", cart.getItems().get(0).getCurrency());
    }

    @Test
    void updateItemQtyUpdatesCounterAndPersists() {
        // given
        final UUID cartId = exitingCart();
        UUID itemId = service.addItemToCart(cartId, new CartAddItemRequest("P1", new BigDecimal("10.00"), "PLN", 2));
        ChangeNumberOfItemRequest change = new ChangeNumberOfItemRequest(itemId, 5);

        // when
        service.updateItemInCart(cartId, itemId, change);

        // then
        Cart cart = repo.find(cartId);
        assertEquals(5, cart.getNumberOfItems());
        assertEquals(1, cart.getItems().size());
        assertEquals(5, cart.getItems().get(0).getQty());
    }

    @Test
    void removeItemUpdatesCounterAndPersists() {
        // given
        final UUID cartId = exitingCart();
        UUID itemA = service.addItemToCart(cartId, new CartAddItemRequest("A", new BigDecimal("10.00"), "PLN", 2));
        UUID itemB = service.addItemToCart(cartId, new CartAddItemRequest("B", new BigDecimal("5.00"), "PLN", 3));

        // when
        service.removeItemFromCart(cartId, itemA);

        // then
        Cart cart = repo.find(cartId);
        assertEquals(3, cart.getNumberOfItems());
        assertEquals(1, cart.getItems().size());
        assertEquals(itemB, cart.getItems().get(0).getId());
    }

    @Test
    void updateItemsInBatchPersistsAllChanges() {
        // given
        final UUID cartId = exitingCart();
        UUID itemA = service.addItemToCart(cartId, new CartAddItemRequest("A", new BigDecimal("10.00"), "PLN", 2));
        UUID itemB = service.addItemToCart(cartId, new CartAddItemRequest("B", new BigDecimal("5.00"), "PLN", 3));
        List<ChangeNumberOfItemRequest> batch = List.of(
                new ChangeNumberOfItemRequest(itemA, 1),
                new ChangeNumberOfItemRequest(itemB, 6)
        );

        // when
        service.updateItemsInCart(cartId, batch);

        // then
        Cart cart = repo.find(cartId);
        assertEquals(7, cart.getNumberOfItems());
        assertEquals(2, cart.getItems().size());
        assertEquals(1, cart.getItems().stream().filter(i -> i.getId().equals(itemA)).findFirst().orElseThrow().getQty());
        assertEquals(6, cart.getItems().stream().filter(i -> i.getId().equals(itemB)).findFirst().orElseThrow().getQty());
    }

    @Test
    void getCartReturnsDtoReflectingAggregate() {
        // given
        final UUID cartId = exitingCart();
        service.addItemToCart(cartId, new CartAddItemRequest("A", new BigDecimal("10.00"), "PLN", 2));
        service.addItemToCart(cartId, new CartAddItemRequest("B", new BigDecimal("5.00"), "PLN", 1));

        // when
        CartResponse resp = service.getCart(cartId);

        // then
        assertEquals(cartId, resp.id());
        assertEquals(3, resp.numberOfItems());
        assertEquals(2, resp.items().size());
        assertEquals("PLN", resp.items().get(0).currency());
        assertEquals("PLN", resp.items().get(1).currency());
    }

    private static class InMemoryCartRepository implements CartRepository {
        private final Map<UUID, Cart> db = new ConcurrentHashMap<>();

        @Override
        public Cart find(UUID cartId) {
            Cart cart = db.get(cartId);
            if (cart == null) throw new IllegalStateException("Cart not found: " + cartId);
            return deepCopy(cart);
        }

        @Override
        public void save(Cart cart) {
            db.put(cart.getId(), deepCopy(cart));
        }

        private Cart deepCopy(Cart src) {
            List<CartItem> itemsCopy = new ArrayList<>();
            for (CartItem it : src.getItems()) {
                itemsCopy.add(new CartItem(it.getId(), it.getProductCode(), it.getPrice(), it.getCurrency(), it.getQty()));
            }
            return new Cart(src.getId(), src.getCreatedAt(), src.getNumberOfItems(), src.getVersion(), itemsCopy);
        }
    }
}
