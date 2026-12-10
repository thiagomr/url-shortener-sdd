package com.example.url.observability;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Filter;
import io.micronaut.http.filter.HttpServerFilter;
import io.micronaut.http.filter.ServerFilterChain;
import io.micronaut.core.async.publisher.Publishers;
import org.reactivestreams.Publisher;

@Filter("/**")
public class HttpMetricsFilter implements HttpServerFilter {
    private final UrlMetrics metrics;

    public HttpMetricsFilter(UrlMetrics metrics) {
        this.metrics = metrics;
    }

    @Override
    public Publisher<MutableHttpResponse<?>> doFilter(HttpRequest<?> request, ServerFilterChain chain) {
        long started = System.nanoTime();
        return Publishers.map(chain.proceed(request), response -> {
                    metrics.httpRequest(
                        request.getMethodName(), route(request), response.getStatus().getCode(),
                        response.getStatus().getCode() >= 400 ? "error" : "success",
                        System.nanoTime() - started);
                    return response;
                });
    }

    private String route(HttpRequest<?> request) {
        String path = request.getPath();
        if (path.equals("/urls")) {
            return "/urls";
        }
        if (path.endsWith("/analytics")) {
            return "/{code}/analytics";
        }
        if (path.matches("/[^/]+")) {
            return "/{code}";
        }
        if (path.equals("/prometheus")) {
            return "/prometheus";
        }
        return "/other";
    }
}
