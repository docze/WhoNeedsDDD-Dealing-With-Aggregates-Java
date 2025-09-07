package com.whoneedsddd.dealingwithaggregates;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class CartJdbcFactory {

    private static final String SELECT_CART =
            "SELECT id, created_at, number_of_items, version FROM cart WHERE id = ?";

    private static final String SELECT_ITEMS =
            "SELECT id, product_code, price, currency, qty FROM cart_item WHERE cart_id = ?";

    private static final String UPDATE_CART =
            "UPDATE cart SET number_of_items = ?, version = version + 1 WHERE id = ? AND version = ?";

    private static final String DELETE_ITEMS_BY_CART =
            "DELETE FROM cart_item WHERE cart_id = ?";

    private static final String INSERT_ITEM =
            "INSERT INTO cart_item (id, cart_id, product_code, price, currency, qty) VALUES (?, ?, ?, ?, ?, ?)";

    private static final String DELETE_CART =
            "DELETE FROM cart WHERE id = ?";

    private static final String INSERT_CART =
            "INSERT INTO cart (id, created_at, version, number_of_items) VALUES (?, ?, ?, ?)";

    public Cart find(Connection connection, UUID cartId) throws SQLException {
        UUID id;
        OffsetDateTime createdAt;
        int numberOfItems;
        int version;

        try (PreparedStatement ps = connection.prepareStatement(SELECT_CART)) {
            ps.setObject(1, cartId, Types.OTHER);
            try (ResultSet rs = ps.executeQuery()) {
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
        try (PreparedStatement ps = connection.prepareStatement(SELECT_ITEMS)) {
            ps.setObject(1, cartId, Types.OTHER);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID itemId = (UUID) rs.getObject("id");
                    String productCode = rs.getString("product_code");
                    BigDecimal price = rs.getBigDecimal("price");
                    String currency = rs.getString("currency");
                    int qty = rs.getInt("qty");
                    items.add(new CartItem(itemId, productCode, price, currency, qty));
                }
            }
        }

        return new Cart(id, createdAt, numberOfItems, version, items);
    }

    public void save(Connection connection, Cart cart) throws SQLException {
        try (PreparedStatement upd = connection.prepareStatement(UPDATE_CART)) {
            upd.setInt(1, cart.getNumberOfItems());
            upd.setObject(2, cart.getId(), Types.OTHER);
            upd.setInt(3, cart.getVersion());
            int rows = upd.executeUpdate();

            if (rows == 0) {
                try (PreparedStatement insCart = connection.prepareStatement(INSERT_CART)) {
                    insCart.setObject(1, cart.getId(), Types.OTHER);
                    insCart.setObject(2, cart.getCreatedAt());
                    insCart.setInt(3, cart.getVersion());
                    insCart.setInt(4, cart.getNumberOfItems());
                    insCart.executeUpdate();
                }
            }
        }

        try (PreparedStatement del = connection.prepareStatement(DELETE_ITEMS_BY_CART)) {
            del.setObject(1, cart.getId(), Types.OTHER);
            del.executeUpdate();
        }

        try (PreparedStatement ins = connection.prepareStatement(INSERT_ITEM)) {
            for (CartItem item : cart.getItems()) {
                ins.setObject(1, item.getId(), Types.OTHER);
                ins.setObject(2, cart.getId(), Types.OTHER);
                ins.setString(3, item.getProductCode());
                ins.setBigDecimal(4, item.getPrice());
                ins.setString(5, item.getCurrency());
                ins.setInt(6, item.getQty());
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }


    public void delete(Connection connection, UUID cartId) throws SQLException {
        try (PreparedStatement delItems = connection.prepareStatement(DELETE_ITEMS_BY_CART)) {
            delItems.setObject(1, cartId, Types.OTHER);
            delItems.executeUpdate();
        }
        try (PreparedStatement delCart = connection.prepareStatement(DELETE_CART)) {
            delCart.setObject(1, cartId, Types.OTHER);
            delCart.executeUpdate();
        }
    }
}
