package com.example.url.persistence;

import com.example.url.domain.UrlRecord;
import java.util.Optional;

public interface UrlRepository {
    UrlRecord save(UrlRecord record);
    Optional<UrlRecord> findByCode(String code);
}
