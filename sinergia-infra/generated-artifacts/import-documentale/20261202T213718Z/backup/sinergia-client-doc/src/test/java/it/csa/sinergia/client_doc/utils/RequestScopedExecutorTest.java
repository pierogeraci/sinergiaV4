package it.csa.sinergia.client_doc.utils;

import it.csa.sinergia.utils.utils.RequestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RequestScopedExecutorTest {

    private final RequestScopedExecutor executor = new RequestScopedExecutor(1);

    @AfterEach
    void cleanup() {
        executor.shutdown();
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
        RequestContext.clear();
    }

    @Test
    void propagatesRequestIdentityAndPreservesOrder() {
        Authentication user = new TestingAuthenticationToken("mario", "x");
        SecurityContextHolder.getContext().setAuthentication(user);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("x-profile-id", "P1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestContext.getContext().setHeaderParameter(ConstantsParameters.TOKEN, "T");

        List<String> results = executor.mapAll(List.of("a", "b", "c"), value -> value + ":"
                + SecurityContextHolder.getContext().getAuthentication().getName() + ":"
                + ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes())
                        .getRequest().getHeader("x-profile-id") + ":"
                + RequestContext.getContext().getHeaderParameter(ConstantsParameters.TOKEN));

        assertEquals(List.of("a:mario:P1:T", "b:mario:P1:T", "c:mario:P1:T"), results);
    }

    @Test
    void clearsContextsAfterEachTask() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("mario", "x"));
        RequestContext.getContext().setHeaderParameter(ConstantsParameters.TOKEN, "T");
        executor.mapAll(List.of(1), value -> value);

        SecurityContextHolder.clearContext();
        RequestContext.clear();
        // Same single pool thread, called without any request identity: nothing must leak.
        List<String> leaked = executor.mapAll(List.of(1), value ->
                SecurityContextHolder.getContext().getAuthentication() + "|"
                        + RequestContextHolder.getRequestAttributes() + "|"
                        + RequestContext.getContext().getHeaderParameter(ConstantsParameters.TOKEN));
        assertEquals(List.of("null|null|null"), leaked);
    }

    @Test
    void rethrowsTaskFailures() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> executor.mapAll(List.of(1, 2), value -> {
                    if (value == 2) throw new IllegalStateException("boom");
                    return value;
                }));
        assertEquals("boom", error.getMessage());
    }

    @Test
    void rejectsInvalidParallelism() {
        assertThrows(IllegalArgumentException.class, () -> new RequestScopedExecutor(0));
    }

    @Test
    void runsTasksConcurrentlyWithinTheConfiguredLimitAndKeepsInputOrder() {
        RequestScopedExecutor boundedExecutor = new RequestScopedExecutor(2);
        CountDownLatch firstTwoEntered = new CountDownLatch(2);
        AtomicInteger active = new AtomicInteger();
        AtomicInteger maxActive = new AtomicInteger();
        try {
            List<Integer> results = boundedExecutor.mapAll(List.of(0, 1, 2, 3), value -> {
                int nowActive = active.incrementAndGet();
                maxActive.accumulateAndGet(nowActive, Math::max);
                try {
                    if (value < 2) {
                        firstTwoEntered.countDown();
                        if (!firstTwoEntered.await(2, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Tasks did not run concurrently");
                        }
                    }
                    return value;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                } finally {
                    active.decrementAndGet();
                }
            });
            assertEquals(List.of(0, 1, 2, 3), results);
            assertEquals(2, maxActive.get());
        } finally {
            boundedExecutor.shutdown();
        }
    }
}
