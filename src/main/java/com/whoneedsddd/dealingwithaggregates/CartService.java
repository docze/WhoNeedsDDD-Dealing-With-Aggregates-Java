package com.whoneedsddd.dealingwithaggregates;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class CartService {

    private final DataSource dataSource;

    public CartService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public UUID createCart() {
        UUID cartId = UUID.randomUUID();
        try (Connection connection = dataSource.getConnection()) {
            String insertCartSql = "INSERT INTO cart (id, created_at, version, number_of_items) VALUES (?, NOW(), 1, 0)";
            try (PreparedStatement stmt = connection.prepareStatement(insertCartSql)) {
                stmt.setObject(1, cartId, Types.OTHER);
                stmt.executeUpdate();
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
                Cart cart = loadCartAggregate(connection, cartId);

                UUID itemId = UUID.randomUUID();
                CartItem newItem = new CartItem(
                        itemId,
                        req.productCode(),
                        req.price(),
                        req.currency(),
                        req.qty()
                );

                cart.addItem(newItem);

                insertItem(connection, cartId, newItem);
                updateCartItemsCountAbsolute(connection, cartId, cart.getNumberOfItems());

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
            Cart cart = loadCartAggregate(connection, cartId);
            List<CartItemResponse> items = cart.getItems().stream()
                    .map(i -> new CartItemResponse(i.getId(), i.getProductCode(), i.getPrice(), i.getCurrency(), i.getQty()))
                    .collect(Collectors.toList());
            return new CartResponse(
                    cart.getId(),
                    cart.getCreatedAt(),
                    cart.getNumberOfItems(),
                    cart.getVersion(),
                    items
            );
        } catch (SQLException e) {
            throw new IllegalStateException("Error retrieving cart", e);
        }
    }

    public void removeItemFromCart(UUID cartId, UUID itemId) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Cart cart = loadCartAggregate(connection, cartId);

                cart.removeItem(itemId);

                deleteItem(connection, cartId, itemId);
                updateCartItemsCountAbsolute(connection, cartId, cart.getNumberOfItems());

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
                Cart cart = loadCartAggregate(connection, cartId);

                CartItem existing = findItem(cart, itemId);
                int oldQty = existing.getQty();
                cart.changeItemQty(itemId, req.qty());

                updateItemQty(connection, cartId, itemId, req.qty());
                updateCartItemsCountAbsolute(connection, cartId, cart.getNumberOfItems());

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
                Cart cart = loadCartAggregate(connection, cartId);

                for (ChangeNumberOfItemRequest r : requests) {
                    cart.changeItemQty(r.itemId(), r.qty());
                }

                for (ChangeNumberOfItemRequest r : requests) {
                    updateItemQty(connection, cartId, r.itemId(), r.qty());
                }

                updateCartItemsCountAbsolute(connection, cartId, cart.getNumberOfItems());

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

    private Cart loadCartAggregate(Connection connection, UUID cartId) throws SQLException {
        UUID id;
        OffsetDateTime createdAt;
        int numberOfItems;
        int version;

        String selectCartSql = "SELECT id, created_at, number_of_items, version FROM cart WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(selectCartSql)) {
            stmt.setObject(1, cartId, Types.OTHER);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("Cart not found: " + cartId);
                }
                id = (UUID) rs.getObject("id");
                createdAt = rs.getObject("created_at", OffsetDateTime.class);
                numberOfItems = rs.getInt("number_of_items");
                version = rs.getInt("version");
            }
        }

        List<CartItem> items = new ArrayList<>();
        String selectItemsSql = "SELECT id, product_code, price, currency, qty FROM cart_item WHERE cart_id = ?";
        try (PreparedStatement itemStmt = connection.prepareStatement(selectItemsSql)) {
            itemStmt.setObject(1, cartId, Types.OTHER);
            try (ResultSet itemRs = itemStmt.executeQuery()) {
                while (itemRs.next()) {
                    UUID itemId = (UUID) itemRs.getObject("id");
                    String productCode = itemRs.getString("product_code");
                    BigDecimal price = itemRs.getBigDecimal("price");
                    String currency = itemRs.getString("currency");
                    int qty = itemRs.getInt("qty");

                    items.add(new CartItem(itemId, productCode, price, currency, qty));
                }
            }
        }

        return new Cart(id, createdAt, numberOfItems, version, items);
    }

    private void insertItem(Connection connection, UUID cartId, CartItem item) throws SQLException {
        String insertItemSql = "INSERT INTO cart_item (id, cart_id, product_code, price, currency, qty) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(insertItemSql)) {
            stmt.setObject(1, item.getId(), Types.OTHER);
            stmt.setObject(2, cartId, Types.OTHER);
            stmt.setString(3, item.getProductCode());
            stmt.setBigDecimal(4, item.getPrice());
            stmt.setString(5, item.getCurrency());
            stmt.setInt(6, item.getQty());
            stmt.executeUpdate();
        }
    }

    private void deleteItem(Connection connection, UUID cartId, UUID itemId) throws SQLException {
        String deleteItemSql = "DELETE FROM cart_item WHERE id = ? AND cart_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(deleteItemSql)) {
            stmt.setObject(1, itemId, Types.OTHER);
            stmt.setObject(2, cartId, Types.OTHER);
            int rows = stmt.executeUpdate();
            if (rows == 0) {
                throw new IllegalStateException("Item not found in cart");
            }
        }
    }

    private void updateItemQty(Connection connection, UUID cartId, UUID itemId, int newQty) throws SQLException {
        String updateItemSql = "UPDATE cart_item SET qty = ? WHERE id = ? AND cart_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(updateItemSql)) {
            stmt.setInt(1, newQty);
            stmt.setObject(2, itemId, Types.OTHER);
            stmt.setObject(3, cartId, Types.OTHER);
            int rows = stmt.executeUpdate();
            if (rows == 0) {
                throw new IllegalStateException("Item not found in cart");
            }
        }
    }

    private void updateCartItemsCountAbsolute(Connection connection, UUID cartId, int absoluteCount) throws SQLException {
        String updateCartSql = "UPDATE cart SET number_of_items = ? WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(updateCartSql)) {
            stmt.setInt(1, absoluteCount);
            stmt.setObject(2, cartId, Types.OTHER);
            stmt.executeUpdate();
        }
    }

    private CartItem findItem(Cart cart, UUID itemId) {
        return cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Item not found in cart"));
    }
}
