package com.example.url.persistence;

import com.example.url.domain.UrlRecord;
import jakarta.inject.Singleton;
import javax.sql.DataSource;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

@Singleton
public class JdbcUrlRepository implements UrlRepository {
    private final DataSource dataSource;

    public JdbcUrlRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public UrlRecord save(UrlRecord record) {
        var sql = "INSERT INTO urls (code, destination, expires_at) VALUES (?, ?, ?)";
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, record.code());
            statement.setString(2, record.destination());
            if (record.expiresAt() == null) {
                statement.setTimestamp(3, null);
            } else {
                statement.setTimestamp(3, Timestamp.from(record.expiresAt()));
            }
            statement.executeUpdate();
            return record;
        } catch (SQLException exception) {
            if ("23505".equals(exception.getSQLState())) {
                throw new DuplicateCodeException(record.code());
            }
            throw new RepositoryException("Unable to save URL", exception);
        }
    }

    @Override
    public Optional<UrlRecord> findByCode(String code) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(
                     "SELECT code, destination, expires_at FROM urls WHERE code = ?")) {
            statement.setString(1, code);
            try (var results = statement.executeQuery()) {
                if (!results.next()) {
                    return Optional.empty();
                }
                var expiration = results.getTimestamp("expires_at");
                return Optional.of(new UrlRecord(
                        results.getString("code"),
                        results.getString("destination"),
                        expiration == null ? null : expiration.toInstant()));
            }
        } catch (SQLException exception) {
            throw new RepositoryException("Unable to load URL", exception);
        }
    }
}
