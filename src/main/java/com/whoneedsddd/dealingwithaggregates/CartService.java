package com.whoneedsddd.dealingwithaggregates;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    public UUID addItemToCart(UUID cartId, CartAddItemRequest item) {
        if (item.qty() <= 0) {
            throw new IllegalArgumentException("Quantity must be > 0");
        }
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ensureCurrencyCompatible(connection, cartId, item.currency());

                UUID itemId = UUID.randomUUID();
                String insertItemSql = "INSERT INTO cart_item (id, cart_id, product_code, price, currency, qty) " +
                        "VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = connection.prepareStatement(insertItemSql)) {
                    stmt.setObject(1, itemId, Types.OTHER);
                    stmt.setObject(2, cartId, Types.OTHER);
                    stmt.setString(3, item.productCode());
                    stmt.setBigDecimal(4, item.price());
                    stmt.setString(5, item.currency());
                    stmt.setInt(6, item.qty());
                    stmt.executeUpdate();
                }

                String updateCartSql = "UPDATE cart SET number_of_items = number_of_items + ? WHERE id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(updateCartSql)) {
                    stmt.setInt(1, item.qty());
                    stmt.setObject(2, cartId, Types.OTHER);
                    stmt.executeUpdate();
                }

                validateCartOrThrow(connection, cartId);

                connection.commit();
                return itemId;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw new RuntimeException("Error adding item to cart", ex);
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error adding item to cart", e);
        }
    }

    public CartResponse getCart(UUID cartId) {
        try (Connection connection = dataSource.getConnection()) {
            String selectCartSql = "SELECT id, created_at, number_of_items, version FROM cart WHERE id = ?";
            try (PreparedStatement stmt = connection.prepareStatement(selectCartSql)) {
                stmt.setObject(1, cartId, Types.OTHER);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        UUID id = (UUID) rs.getObject("id");
                        OffsetDateTime createdAt = rs.getObject("created_at", OffsetDateTime.class);
                        int numberOfItems = rs.getInt("number_of_items");
                        int version = rs.getInt("version");

                        String selectItemsSql = "SELECT id, product_code, price, currency, qty FROM cart_item WHERE cart_id = ?";
                        try (PreparedStatement itemStmt = connection.prepareStatement(selectItemsSql)) {
                            itemStmt.setObject(1, cartId, Types.OTHER);
                            try (ResultSet itemRs = itemStmt.executeQuery()) {
                                List<CartItemResponse> items = new ArrayList<>();
                                while (itemRs.next()) {
                                    UUID itemId = (UUID) itemRs.getObject("id");
                                    String productCode = itemRs.getString("product_code");
                                    BigDecimal price = itemRs.getBigDecimal("price");
                                    String currency = itemRs.getString("currency");
                                    int qty = itemRs.getInt("qty");
                                    items.add(new CartItemResponse(itemId, productCode, price, currency, qty));
                                }
                                return new CartResponse(id, createdAt, numberOfItems, version, items);
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error retrieving cart", e);
        }
        throw new IllegalStateException("Error retrieving cart");
    }

    public void removeItemFromCart(UUID cartId, UUID itemId) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int itemQty = 0;
                String selectItemSql = "SELECT qty FROM cart_item WHERE id = ? AND cart_id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(selectItemSql)) {
                    stmt.setObject(1, itemId, Types.OTHER);
                    stmt.setObject(2, cartId, Types.OTHER);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            itemQty = rs.getInt("qty");
                        } else {
                            throw new IllegalStateException("Item not found in cart");
                        }
                    }
                }

                String deleteItemSql = "DELETE FROM cart_item WHERE id = ? AND cart_id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(deleteItemSql)) {
                    stmt.setObject(1, itemId, Types.OTHER);
                    stmt.setObject(2, cartId, Types.OTHER);
                    stmt.executeUpdate();
                }

                String updateCartSql = "UPDATE cart SET number_of_items = number_of_items - ? WHERE id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(updateCartSql)) {
                    stmt.setInt(1, itemQty);
                    stmt.setObject(2, cartId, Types.OTHER);
                    stmt.executeUpdate();
                }

                validateCartOrThrow(connection, cartId);

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw new RuntimeException("Error removing item from cart", ex);
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error removing item from cart", e);
        }
    }

    public void updateItemInCart(UUID cartId, UUID itemId, ChangeNumberOfItemRequest item) {
        if (item.qty() <= 0) {
            throw new IllegalArgumentException("Quantity must be > 0");
        }
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int oldQty = 0;
                String selectItemSql = "SELECT qty, currency FROM cart_item WHERE id = ? AND cart_id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(selectItemSql)) {
                    stmt.setObject(1, itemId, Types.OTHER);
                    stmt.setObject(2, cartId, Types.OTHER);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            oldQty = rs.getInt("qty");
                        } else {
                            throw new IllegalStateException("Item not found in cart");
                        }
                    }
                }

                String updateCartSql = "UPDATE cart SET number_of_items = number_of_items + ? WHERE id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(updateCartSql)) {
                    stmt.setInt(1, item.qty() - oldQty);
                    stmt.setObject(2, cartId, Types.OTHER);
                    stmt.executeUpdate();
                }

                String updateItemSql = "UPDATE cart_item SET qty = ? WHERE id = ? AND cart_id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(updateItemSql)) {
                    stmt.setInt(1, item.qty());
                    stmt.setObject(2, itemId, Types.OTHER);
                    stmt.setObject(3, cartId, Types.OTHER);
                    int rowsAffected = stmt.executeUpdate();
                    if (rowsAffected == 0) {
                        throw new IllegalStateException("Item not found in cart");
                    }
                }

                // Walidacja po update
                validateCartOrThrow(connection, cartId);

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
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
                for (ChangeNumberOfItemRequest req : requests) {
                    if (req.qty() <= 0) {
                        throw new IllegalArgumentException("Quantity must be > 0 for all items");
                    }

                    int oldQty = 0;
                    String selectItemSql = "SELECT qty FROM cart_item WHERE id = ? AND cart_id = ?";
                    try (PreparedStatement stmt = connection.prepareStatement(selectItemSql)) {
                        stmt.setObject(1, req.itemId(), Types.OTHER);
                        stmt.setObject(2, cartId, Types.OTHER);
                        try (ResultSet rs = stmt.executeQuery()) {
                            if (rs.next()) {
                                oldQty = rs.getInt("qty");
                            } else {
                                throw new IllegalStateException("Item not found in cart");
                            }
                        }
                    }

                    String updateCartSql = "UPDATE cart SET number_of_items = number_of_items + ? WHERE id = ?";
                    try (PreparedStatement stmt = connection.prepareStatement(updateCartSql)) {
                        stmt.setInt(1, req.qty() - oldQty);
                        stmt.setObject(2, cartId, Types.OTHER);
                        stmt.executeUpdate();
                    }

                    String updateItemSql = "UPDATE cart_item SET qty = ? WHERE id = ? AND cart_id = ?";
                    try (PreparedStatement stmt = connection.prepareStatement(updateItemSql)) {
                        stmt.setInt(1, req.qty());
                        stmt.setObject(2, req.itemId(), Types.OTHER);
                        stmt.setObject(3, cartId, Types.OTHER);
                        int rowsAffected = stmt.executeUpdate();
                        if (rowsAffected == 0) {
                            throw new IllegalStateException("Item not found in cart");
                        }
                    }
                }

                validateCartOrThrow(connection, cartId);

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                try { connection.rollback(); } catch (SQLException ignore) {}
                throw new RuntimeException("Error updating items in cart", ex);
            } finally {
                try { connection.setAutoCommit(true); } catch (SQLException ignore) {}
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error updating items in cart", e);
        }
    }

    private void validateCartOrThrow(Connection connection, UUID cartId) throws SQLException {
        String badQtySql = "SELECT COUNT(*) FROM cart_item WHERE cart_id = ? AND qty <= 0";
        try (PreparedStatement stmt = connection.prepareStatement(badQtySql)) {
            stmt.setObject(1, cartId, Types.OTHER);
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    throw new IllegalStateException("Cart contains items with non-positive quantity");
                }
            }
        }

        String distinctCurrencySql = "SELECT COUNT(DISTINCT currency) FROM cart_item WHERE cart_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(distinctCurrencySql)) {
            stmt.setObject(1, cartId, Types.OTHER);
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                int distinct = rs.getInt(1);
                if (distinct > 1) {
                    throw new IllegalStateException("All items in the cart must have the same currency");
                }
            }
        }
    }

    private void ensureCurrencyCompatible(Connection connection, UUID cartId, String newCurrency) throws SQLException {
        String existingCurrencySql = "SELECT currency FROM cart_item WHERE cart_id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(existingCurrencySql)) {
            stmt.setObject(1, cartId, Types.OTHER);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String existing = rs.getString("currency");
                    if (existing != null && !existing.equals(newCurrency)) {
                        throw new IllegalStateException("Currency mismatch: cart uses " + existing + " but item is " + newCurrency);
                    }
                }
            }
        }
    }
}
