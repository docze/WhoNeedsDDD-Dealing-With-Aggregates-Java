package com.whoneedsddd.dealingwithaggregates;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

@Repository
public class CartJdbcRepository implements CartRepository {

    private final DataSource dataSource;
    private final CartJdbcFactory factory;

    public CartJdbcRepository(DataSource dataSource, CartJdbcFactory factory) {
        this.dataSource = dataSource;
        this.factory = factory;
    }

    @Override
    public Cart find(UUID cartId) {
        try (Connection connection = dataSource.getConnection()) {
            return factory.find(connection, cartId);
        } catch (SQLException e) {
            throw new IllegalStateException("Error finding cart " + cartId, e);
        }
    }

    @Override
    public void save(Cart cart) {
        try (Connection connection = dataSource.getConnection()) {
            boolean prevAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                factory.save(connection, cart);
                connection.commit();
            } catch (Exception ex) {
                try { connection.rollback(); } catch (SQLException ignore) {}
                throw ex;
            } finally {
                try { connection.setAutoCommit(prevAutoCommit); } catch (SQLException ignore) {}
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error saving cart " + cart.getId(), e);
        }
    }
}
