package com.example.url.observability;

import io.micronaut.core.annotation.Order;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Filter;
import io.micronaut.http.filter.HttpServerFilter;
import io.micronaut.http.filter.ServerFilterChain;
import org.reactivestreams.Publisher;
import org.reactivestreams.Subscriber;
import org.reactivestreams.Subscription;
import org.slf4j.MDC;

import java.util.UUID;
import java.util.regex.Pattern;

@Filter("/**")
@Order(-100)
public class RequestCorrelationFilter implements HttpServerFilter {
    public static final String HEADER = "X-Request-ID";
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    public Publisher<MutableHttpResponse<?>> doFilter(HttpRequest<?> request, ServerFilterChain chain) {
        String supplied = request.getHeaders().get(HEADER);
        String requestId = supplied != null && SAFE_ID.matcher(supplied).matches()
                ? supplied
                : UUID.randomUUID().toString();
        MDC.put("requestId", requestId);
        Publisher<MutableHttpResponse<?>> delegate = chain.proceed(request);
        return subscriber -> delegate.subscribe(new Subscriber<MutableHttpResponse<?>>() {
            @Override
            public void onSubscribe(Subscription subscription) {
                subscriber.onSubscribe(subscription);
            }

            @Override
            public void onNext(MutableHttpResponse<?> response) {
                subscriber.onNext(response.header(HEADER, requestId));
                MDC.remove("requestId");
            }

            @Override
            public void onError(Throwable throwable) {
                MDC.remove("requestId");
                subscriber.onError(throwable);
            }

            @Override
            public void onComplete() {
                MDC.remove("requestId");
                subscriber.onComplete();
            }
        });
    }
}
