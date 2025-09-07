package com.whoneedsddd.dealingwithaggregates;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
public class CartController {

    private final DataSource dataSource;

    public CartController( DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @PostMapping("/cart")
    public ResponseEntity<CartCreatedResponse> createCart() {
        UUID cartId = UUID.randomUUID();
        try (Connection connection = dataSource.getConnection()) {
            String insertCartSql = "INSERT INTO cart (id, created_at, version) VALUES (?, NOW(), 1)";
            try (PreparedStatement stmt = connection.prepareStatement(insertCartSql)) {
                stmt.setObject(1, cartId, Types.OTHER);
                stmt.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error creating cart", e);
        }
        final CartCreatedResponse cartCreatedResponse = new CartCreatedResponse(cartId);
        return ResponseEntity.ok(cartCreatedResponse);
    }

    @PostMapping("/cart/{cartId}/item")
    public ResponseEntity<?> addItemToCart(@PathVariable(name = "cartId") UUID cartId, @RequestBody CartAddItemRequest item) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);

            try {
                UUID itemId = UUID.randomUUID();
                String insertItemSql = "INSERT INTO cart_item (id, cart_id, product_code, price, currency, qty) " +
                        "VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = connection.prepareStatement(insertItemSql)) {
                    stmt.setObject(1, itemId, Types.OTHER);
                    stmt.setObject(2, cartId, Types.OTHER);
                    stmt.setString(3, item.productCode);
                    stmt.setBigDecimal(4, item.price);
                    stmt.setString(5, item.currency);
                    stmt.setInt(6, item.qty);
                    stmt.executeUpdate();
                }

                // Update the number of items in the cart
                String updateCartSql = "UPDATE cart SET number_of_items = number_of_items + ? WHERE id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(updateCartSql)) {
                    stmt.setInt(1, item.qty);
                    stmt.setObject(2, cartId, Types.OTHER);
                    stmt.executeUpdate();
                }

                // Commit transaction
                connection.commit();
            } catch (SQLException e) {
                // Rollback transaction in case of error
                connection.rollback();
                throw new RuntimeException("Error adding item to cart", e);
            } finally {
                // Restore auto-commit mode
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error adding item to cart", e);
        }

        return ResponseEntity.accepted().build();
    }

    @GetMapping("/cart/{cartId}")
    public ResponseEntity<CartResponse> getCart(@PathVariable(name = "cartId") UUID cartId) {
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

                        String selectItemsSql = "SELECT id, product_code, price, currency, qty, position FROM cart_item WHERE cart_id = ?";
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
                                    int position = itemRs.getInt("position");

                                    CartItemResponse item = new CartItemResponse(itemId, productCode, price, currency, qty);
                                    items.add(item);
                                }
                                return ResponseEntity.ok(new CartResponse(id, createdAt, numberOfItems, version, items));
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) {
            return ResponseEntity.status(500).build();
        }
        return ResponseEntity.badRequest().build();
    }

    public record CartCreatedResponse(UUID id) {
    }

    public record CartAddItemRequest(
            String productCode,
            BigDecimal price,
            String currency,
            int qty
    ) {
    }

    public record CartResponse(UUID id, OffsetDateTime createdAt, int numberOfItems, int version, List<CartItemResponse> items) {
    }

    public record CartItemResponse(
            UUID id,
            String productCode,
            BigDecimal price,
            String currency,
            int qty
    ) {
    }
}
