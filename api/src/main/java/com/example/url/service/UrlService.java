package com.example.url.service;

import com.example.url.domain.CodeGenerator;
import com.example.url.domain.UrlRecord;
import com.example.url.domain.UrlValidator;
import com.example.url.persistence.DuplicateCodeException;
import com.example.url.persistence.UrlRepository;
import jakarta.inject.Singleton;
import java.time.Instant;

@Singleton
public class UrlService {
    private static final int MAX_GENERATION_ATTEMPTS = 5;
    private final UrlRepository repository;
    private final CodeGenerator generator;
    private final UrlValidator validator;

    public UrlService(UrlRepository repository, CodeGenerator generator, UrlValidator validator) {
        this.repository = repository;
        this.generator = generator;
        this.validator = validator;
    }

    public UrlRecord create(String destination, Instant expiresAt, String alias) {
        return create(destination, expiresAt, alias, null);
    }

    public UrlRecord create(String destination, Instant expiresAt, String alias, String name) {
        validator.validateDestination(destination);
        validator.validateExpiration(expiresAt);
        validator.validateAlias(alias);
        if (alias != null) {
            return repository.save(new UrlRecord(alias, destination, name, expiresAt));
        }
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            try {
                return repository.save(new UrlRecord(generator.generate(), destination, name, expiresAt));
            } catch (DuplicateCodeException exception) {
                if (attempt == MAX_GENERATION_ATTEMPTS - 1) {
                    throw new CodeGenerationException("Unable to generate a unique code", exception);
                }
            }
        }
        throw new CodeGenerationException("Unable to generate a unique code", null);
    }

    public UrlRecord find(String code) {
        return repository.findByCode(code).orElse(null);
    }

    public java.util.List<com.example.url.persistence.UrlRepository.RecentUrl> list(int limit, int offset) {
        return repository.findRecent(limit, offset);
    }

    public long count() {
        return repository.count();
    }
}
