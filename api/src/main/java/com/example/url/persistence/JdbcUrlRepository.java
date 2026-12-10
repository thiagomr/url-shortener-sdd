package com.example.url.persistence;

import com.example.url.domain.UrlRecord;
import jakarta.inject.Singleton;
import javax.sql.DataSource;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.ArrayList;
import java.util.List;

@Singleton
public class JdbcUrlRepository implements UrlRepository {
    private final DataSource dataSource;

    public JdbcUrlRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public UrlRecord save(UrlRecord record) {
        var sql = "INSERT INTO urls (code, destination, name, expires_at, created_at) VALUES (?, ?, ?, ?, ?)";
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, record.code());
            statement.setString(2, record.destination());
            statement.setString(3, record.name());
            if (record.expiresAt() == null) {
                statement.setTimestamp(4, null);
            } else {
                statement.setTimestamp(4, Timestamp.from(record.expiresAt()));
            }
            statement.setTimestamp(5, Timestamp.from(record.createdAt()));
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
                     "SELECT code, destination, name, created_at, expires_at FROM urls WHERE code = ?")) {
            statement.setString(1, code);
            try (var results = statement.executeQuery()) {
                if (!results.next()) {
                    return Optional.empty();
                }
                var expiration = results.getTimestamp("expires_at");
                return Optional.of(new UrlRecord(
                        results.getString("code"),
                        results.getString("destination"),
                        results.getString("name"),
                        results.getTimestamp("created_at").toInstant(),
                        expiration == null ? null : expiration.toInstant()));
            }
        } catch (SQLException exception) {
            throw new RepositoryException("Unable to load URL", exception);
        }
    }

    @Override
        public List<RecentUrl> findRecent(int limit, int offset) {
            var sql = """
                    SELECT u.code, u.destination, u.name, u.created_at, u.expires_at,
                           COUNT(c.event_id) AS clicks
                    FROM urls u LEFT JOIN click_events c ON c.code = u.code
                    GROUP BY u.id, u.code, u.destination, u.name, u.created_at, u.expires_at
                    ORDER BY u.created_at DESC, u.id DESC LIMIT ? OFFSET ?
                    """;
            try (var connection = dataSource.getConnection();
                 var statement = connection.prepareStatement(sql)) {
                statement.setInt(1, limit);
                statement.setInt(2, offset);
                try (var results = statement.executeQuery()) {
                    var records = new ArrayList<RecentUrl>();
                    while (results.next()) {
                        var expiration = results.getTimestamp("expires_at");
                        records.add(new RecentUrl(new UrlRecord(results.getString("code"),
                                results.getString("destination"), results.getString("name"),
                                results.getTimestamp("created_at").toInstant(),
                                expiration == null ? null : expiration.toInstant()),
                                results.getLong("clicks")));
                    }
                    return records;
                }
            } catch (SQLException exception) {
                throw new RepositoryException("Unable to list URLs", exception);
            }
        }

    @Override
    public long count() {
            try (var connection = dataSource.getConnection();
                 var statement = connection.prepareStatement("SELECT COUNT(*) FROM urls");
                 var results = statement.executeQuery()) {
                results.next();
                return results.getLong(1);
            } catch (SQLException exception) {
                throw new RepositoryException("Unable to count URLs", exception);
        }
    }
}
