package com.example.url.api;

import com.example.url.domain.InvalidUrlException;
import com.example.url.persistence.DuplicateCodeException;
import com.example.url.persistence.RepositoryException;
import com.example.url.service.CodeGenerationException;
import com.example.url.service.RedirectService;
import com.example.url.service.UrlService;
import com.example.url.analytics.ClickAnalyticsService;
import com.example.url.analytics.InvalidAnalyticsQueryException;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.QueryValue;
import java.time.Instant;
import jakarta.annotation.Nullable;

@Controller
public class UrlController {
    private final UrlService service;
    private final RedirectService redirectService;
    private final ClickAnalyticsService analyticsService;

    public UrlController(UrlService service, RedirectService redirectService, ClickAnalyticsService analyticsService) {
        this.service = service;
        this.redirectService = redirectService;
        this.analyticsService = analyticsService;
    }

    @Post("/urls")
    public HttpResponse<?> create(HttpRequest<?> httpRequest, @Body CreateUrlRequest request) {
        try {
            return HttpResponse.created(UrlResponse.from(
                    service.create(request.destination(), request.expiresAt(), request.alias(), request.name()),
                    httpRequest.getHeaders().get("Host")));
        } catch (InvalidUrlException exception) {
            return HttpResponse.badRequest(new ErrorResponse(exception.getMessage()));
        } catch (DuplicateCodeException exception) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(new ErrorResponse(exception.getMessage()));
        } catch (CodeGenerationException exception) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(new ErrorResponse(exception.getMessage()));
        } catch (RepositoryException exception) {
            return HttpResponse.serverError(new ErrorResponse(exception.getMessage()));
        }
    }

    @Get("/urls")
    public HttpResponse<?> list(@Nullable @QueryValue("limit") Integer limit,
                                @Nullable @QueryValue("offset") Integer offset,
                                HttpRequest<?> httpRequest) {
        int boundedLimit = limit == null ? 20 : limit;
        int boundedOffset = offset == null ? 0 : offset;
        if (boundedLimit < 1 || boundedLimit > 100 || boundedOffset < 0) {
            return HttpResponse.badRequest(new ErrorResponse("limit must be between 1 and 100 and offset must not be negative"));
        }
        try {
            return HttpResponse.ok(new UrlListResponse(
                    service.list(boundedLimit, boundedOffset).stream().map(item ->
                            UrlListResponse.Item.from(item, "http://" + httpRequest.getHeaders().get("Host"))).toList(),
                    service.count()));
        } catch (RepositoryException exception) {
            return HttpResponse.serverError(new ErrorResponse(exception.getMessage()));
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

    @Get("/{code}/analytics")
    public HttpResponse<?> analytics(String code,
                                    @Nullable @QueryValue("from") String fromDate,
                                    @Nullable @QueryValue("to") String toDate) {
        try {
            return HttpResponse.ok(AnalyticsResponse.from(
                    analyticsService.aggregate(code, fromDate, toDate)));
        } catch (InvalidAnalyticsQueryException exception) {
            return HttpResponse.badRequest(new ErrorResponse(exception.getMessage()));
        }
    }

    @io.micronaut.serde.annotation.Serdeable
    record ErrorResponse(String message) {
    }
}
