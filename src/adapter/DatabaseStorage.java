package adapter;

import domain.EntityInterface;
import domain.Product;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

public class DatabaseStorage implements PersistInterface {
    private static final String DEFAULT_URL = "jdbc:sqlite:products.db";

    private final Connection connection;

    public DatabaseStorage() {
        this(DEFAULT_URL);
    }

    public DatabaseStorage(String jdbcUrl) {
        try {
            this.connection = DriverManager.getConnection(jdbcUrl);
            createSchema();
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao conectar ao SQLite: " + jdbcUrl, e);
        }
    }

    private void createSchema() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS product (" +
                "uuid TEXT PRIMARY KEY, " +
                "sku TEXT NOT NULL, " +
                "name TEXT NOT NULL, " +
                "price NUMERIC NOT NULL, " +
                "date_price TEXT" +
                ")";
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        }
    }

    @Override
    public void save(EntityInterface entity) {
        if (!(entity instanceof Product product)) {
            throw new IllegalArgumentException(
                    "Entidade não suportada: " + entity.getClass().getName());
        }

        String sql = "INSERT INTO product (uuid, sku, name, price, date_price) " +
                "VALUES (?, ?, ?, ?, ?) " +
                "ON CONFLICT(uuid) DO UPDATE SET " +
                "sku = excluded.sku, " +
                "name = excluded.name, " +
                "price = excluded.price, " +
                "date_price = excluded.date_price";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, UUID.randomUUID().toString());
            stmt.setString(2, product.getSku());
            stmt.setString(3, product.getName());
            stmt.setBigDecimal(4, product.getPrice());
            stmt.setString(5,
                    product.getDatePrice() == null ? null : product.getDatePrice().toInstant().toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao salvar produto", e);
        }
    }

    @Override
    public void delete() {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("DELETE FROM product");
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao apagar produtos", e);
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao fechar conexão", e);
        }
    }
}