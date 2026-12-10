package com.example.url.api;

import com.example.url.domain.InvalidUrlException;
import com.example.url.persistence.DuplicateCodeException;
import com.example.url.service.CodeGenerationException;
import com.example.url.service.RedirectService;
import com.example.url.service.UrlService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import java.time.Instant;

@Controller
public class UrlController {
    private final UrlService service;
    private final RedirectService redirectService;

    public UrlController(UrlService service, RedirectService redirectService) {
        this.service = service;
        this.redirectService = redirectService;
    }

    @Post("/urls")
    public HttpResponse<?> create(@Body CreateUrlRequest request) {
        try {
            return HttpResponse.created(UrlResponse.from(
                    service.create(request.destination(), request.expiresAt(), request.alias())));
        } catch (InvalidUrlException exception) {
            return HttpResponse.badRequest(new ErrorResponse(exception.getMessage()));
        } catch (DuplicateCodeException exception) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(new ErrorResponse(exception.getMessage()));
        } catch (CodeGenerationException exception) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(new ErrorResponse(exception.getMessage()));
        }
    }

    @Get("/{code}")
    public HttpResponse<?> redirect(String code) {
        var record = redirectService.findActive(code, Instant.now());
        if (record == null) {
            return HttpResponse.notFound();
        }
        return HttpResponse.status(HttpStatus.FOUND)
                .headers(headers -> headers.location(java.net.URI.create(record.destination())));
    }

    @io.micronaut.serde.annotation.Serdeable
    record ErrorResponse(String message) {
    }
}
