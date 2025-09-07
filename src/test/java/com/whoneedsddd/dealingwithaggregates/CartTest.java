package com.whoneedsddd.dealingwithaggregates;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CartTest {


    @Test
    void addItemWithSameCurrencyIncrementsCounter() {
        // given
        Cart cart = emptyCart();
        CartItem it = item("P1", new BigDecimal("10.00"), "PLN", 2);

        // when
        cart.addItem(it);

        // then
        assertEquals(2, cart.getNumberOfItems());
        assertEquals(1, cart.getItems().size());
    }

    @Test
    void addItemWithDifferentCurrencyThrowsException() {
        // given
        Cart cart = emptyCart();
        cart.addItem(item("P1", new BigDecimal("10.00"), "PLN", 1));

        // when / then
        assertThrows(IllegalStateException.class,
                () -> cart.addItem(item("P2", new BigDecimal("5.00"), "USD", 1)));
    }

    @Test
    void createCartItemWithZeroQtyThrowsException() {
        // given / when / then
        assertThrows(IllegalArgumentException.class,
                () -> new CartItem(UUID.randomUUID(), "P1", new BigDecimal("10.00"), "PLN", 0));
    }

    @Test
    void changeItemQtyToZeroThrowsException() {
        // given
        Cart cart = emptyCart();
        CartItem it = item("P1", new BigDecimal("10.00"), "PLN", 2);
        cart.addItem(it);

        // when / then
        assertThrows(IllegalArgumentException.class,
                () -> cart.changeItemQty(it.getId(), 0));
    }

    @Test
    void numberOfItemsUpdatesOnAddChangeRemove() {
        // given
        Cart cart = emptyCart();
        CartItem a = item("A", new BigDecimal("10.00"), "PLN", 2);
        CartItem b = item("B", new BigDecimal("5.00"), "PLN", 3);

        // when
        cart.addItem(a);
        cart.addItem(b);
        cart.changeItemQty(b.getId(), 1);
        cart.removeItem(a.getId());

        // then
        assertEquals(1, cart.getNumberOfItems());
        assertEquals(1, cart.getItems().size());
        assertEquals(b.getId(), cart.getItems().get(0).getId());
        assertEquals(1, cart.getItems().get(0).getQty());
    }

    @Test
    void constructorWithItemsRecomputesCounterAndValidates() {
        // given
        List<CartItem> items = new ArrayList<>();
        items.add(item("A", new BigDecimal("10.00"), "EUR", 2));
        items.add(item("B", new BigDecimal("1.00"), "EUR", 5));

        // when
        Cart cart = new Cart(UUID.randomUUID(), OffsetDateTime.now(), 999, 7, items);

        // then
        assertEquals(7, cart.getNumberOfItems());
        assertEquals(2, cart.getItems().size());
    }

    @Test
    void removeItemWithUnknownIdThrowsException() {
        // given
        Cart cart = emptyCart();
        CartItem it = item("P1", new BigDecimal("10.00"), "PLN", 1);
        cart.addItem(it);

        // when / then
        assertThrows(IllegalArgumentException.class,
                () -> cart.removeItem(UUID.randomUUID()));
    }

    @Test
    void changeItemQtyWithUnknownIdThrowsException() {
        // given
        Cart cart = emptyCart();
        CartItem it = item("P1", new BigDecimal("10.00"), "PLN", 1);
        cart.addItem(it);

        // when / then
        assertThrows(IllegalArgumentException.class,
                () -> cart.changeItemQty(UUID.randomUUID(), 3));
    }

    private CartItem item(String product, BigDecimal price, String currency, int qty) {
        return new CartItem(UUID.randomUUID(), product, price, currency, qty);
    }

    private Cart emptyCart() {
        return new Cart(UUID.randomUUID(), OffsetDateTime.now(), 0, 1);
    }

}
