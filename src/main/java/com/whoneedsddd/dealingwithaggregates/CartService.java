package com.whoneedsddd.dealingwithaggregates;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.*;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class CartService {

    private final DataSource dataSource;
    private final CartJdbcFactory factory;

    public CartService(DataSource dataSource, CartJdbcFactory factory) {
        this.dataSource = dataSource;
        this.factory = factory;
    }

    public UUID createCart() {
        UUID cartId = UUID.randomUUID();
        try (Connection connection = dataSource.getConnection()) {
            String sql = "INSERT INTO cart (id, created_at, version, number_of_items) VALUES (?, NOW(), 1, 0)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setObject(1, cartId, Types.OTHER);
                ps.executeUpdate();
            }
            return cartId;
        } catch (SQLException e) {
            throw new IllegalStateException("Error creating cart", e);
        }
    }

    public UUID addItemToCart(UUID cartId, CartAddItemRequest req) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Cart cart = factory.find(connection, cartId);

                UUID itemId = UUID.randomUUID();
                CartItem newItem = new CartItem(itemId, req.productCode(), req.price(), req.currency(), req.qty());
                cart.addItem(newItem);

                factory.save(connection, cart);

                connection.commit();
                return itemId;
            } catch (RuntimeException | SQLException ex) {
                try { connection.rollback(); } catch (SQLException ignore) {}
                throw new RuntimeException("Error adding item to cart", ex);
            } finally {
                try { connection.setAutoCommit(true); } catch (SQLException ignore) {}
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error adding item to cart", e);
        }
    }

    public CartResponse getCart(UUID cartId) {
        try (Connection connection = dataSource.getConnection()) {
            Cart cart = factory.find(connection, cartId);
            var items = cart.getItems().stream()
                    .map(i -> new CartItemResponse(i.getId(), i.getProductCode(), i.getPrice(), i.getCurrency(), i.getQty()))
                    .collect(Collectors.toList());
            return new CartResponse(cart.getId(), cart.getCreatedAt(), cart.getNumberOfItems(), cart.getVersion(), items);
        } catch (SQLException e) {
            throw new IllegalStateException("Error retrieving cart", e);
        }
    }

    public void removeItemFromCart(UUID cartId, UUID itemId) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Cart cart = factory.find(connection, cartId);
                cart.removeItem(itemId);
                factory.save(connection, cart);
                connection.commit();
            } catch (RuntimeException | SQLException ex) {
                try { connection.rollback(); } catch (SQLException ignore) {}
                throw new RuntimeException("Error removing item from cart", ex);
            } finally {
                try { connection.setAutoCommit(true); } catch (SQLException ignore) {}
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error removing item from cart", e);
        }
    }

    public void updateItemInCart(UUID cartId, UUID itemId, ChangeNumberOfItemRequest req) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Cart cart = factory.find(connection, cartId);
                cart.changeItemQty(itemId, req.qty());
                factory.save(connection, cart);
                connection.commit();
            } catch (RuntimeException | SQLException ex) {
                try { connection.rollback(); } catch (SQLException ignore) {}
                throw new IllegalStateException("Error updating item in cart", ex);
            } finally {
                try { connection.setAutoCommit(true); } catch (SQLException ignore) {}
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error updating item in cart", e);
        }
    }

    public void updateItemsInCart(UUID cartId, List<ChangeNumberOfItemRequest> requests) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Cart cart = factory.find(connection, cartId);
                for (ChangeNumberOfItemRequest r : requests) {
                    cart.changeItemQty(r.itemId(), r.qty());
                }
                factory.save(connection, cart);
                connection.commit();
            } catch (RuntimeException | SQLException ex) {
                try { connection.rollback(); } catch (SQLException ignore) {}
                throw new RuntimeException("Error updating items in cart", ex);
            } finally {
                try { connection.setAutoCommit(true); } catch (SQLException ignore) {}
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error updating items in cart", e);
        }
    }

    public void deleteCart(UUID cartId) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                factory.delete(connection, cartId);
                connection.commit();
            } catch (RuntimeException | SQLException ex) {
                try { connection.rollback(); } catch (SQLException ignore) {}
                throw new RuntimeException("Error deleting cart", ex);
            } finally {
                try { connection.setAutoCommit(true); } catch (SQLException ignore) {}
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error deleting cart", e);
        }
    }
}
