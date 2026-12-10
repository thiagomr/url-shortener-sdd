package com.example.url.persistence;

import com.example.url.domain.UrlRecord;
import java.util.Optional;
import java.util.List;

public interface UrlRepository {
    UrlRecord save(UrlRecord record);
    Optional<UrlRecord> findByCode(String code);
    default List<RecentUrl> findRecent(int limit, int offset) {
        throw new UnsupportedOperationException("Recent URL listing is not supported");
    }
    default long count() {
        throw new UnsupportedOperationException("URL counting is not supported");
    }

    record RecentUrl(UrlRecord record, long clicks) {
    }
}
