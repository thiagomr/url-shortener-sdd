package com.example.url.analytics;

import jakarta.inject.Singleton;
import javax.sql.DataSource;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Singleton
public class JdbcClickAnalyticsRepository implements ClickAnalyticsRepository {
    private final DataSource dataSource;

    public JdbcClickAnalyticsRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(ClickEvent event) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(
                     "INSERT INTO click_events (event_id, code, occurred_at) VALUES (?, ?, ?)")) {
            statement.setObject(1, event.eventId());
            statement.setString(2, event.code());
            statement.setTimestamp(3, Timestamp.from(event.occurredAt()));
            statement.executeUpdate();
        } catch (SQLException exception) {
            if (!"23505".equals(exception.getSQLState())) {
                throw new AnalyticsRepositoryException("Unable to save click event", exception);
            }
        }
    }

    @Override
    public long count(String code, java.time.Instant from, java.time.Instant to) {
        var sql = "SELECT COUNT(*) FROM click_events WHERE code = ?"
                + " AND occurred_at >= ? AND occurred_at < ?";
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            statement.setTimestamp(2, Timestamp.from(from));
            statement.setTimestamp(3, Timestamp.from(to));
            try (var results = statement.executeQuery()) {
                results.next();
                return results.getLong(1);
            }
        } catch (SQLException exception) {
            throw new AnalyticsRepositoryException("Unable to count click events", exception);
        }
    }

    @Override
    public List<DailyClicks> countByDay(String code, java.time.Instant from, java.time.Instant to) {
        var sql = """
                SELECT CAST(occurred_at AT TIME ZONE 'UTC' AS DATE) AS click_day, COUNT(*)
                FROM click_events
                WHERE code = ? AND occurred_at >= ? AND occurred_at < ?
                GROUP BY click_day ORDER BY click_day
                """;
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            statement.setTimestamp(2, Timestamp.from(from));
            statement.setTimestamp(3, Timestamp.from(to));
            try (var results = statement.executeQuery()) {
                var days = new ArrayList<DailyClicks>();
                while (results.next()) {
                    days.add(new DailyClicks(
                            results.getDate(1).toLocalDate().atStartOfDay(java.time.ZoneOffset.UTC).toInstant(),
                            results.getLong(2)));
                }
                return days;
            }
        } catch (SQLException exception) {
            throw new AnalyticsRepositoryException("Unable to group click events", exception);
        }
    }
}
