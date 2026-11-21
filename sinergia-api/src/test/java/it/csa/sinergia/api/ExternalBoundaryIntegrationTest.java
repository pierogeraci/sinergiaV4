package it.csa.sinergia.api;

import com.sun.net.httpserver.HttpServer;
import it.csa.sinergia.api.config.*;
import it.csa.sinergia.api.exceptions.ExceptionHandling;
import it.csa.sinergia.api.security.*;
import it.csa.sinergia.api.utils.ExternalRestTemplate;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.util.*;
import java.net.*;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Real servlet container, multipart parser, security chain and downstream HTTP. */
@SpringBootTest(classes = ExternalBoundaryIntegrationTest.Config.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"cors.url=http://localhost", "spring.main.allow-bean-definition-overriding=true",
                "api.limits.file-bytes=100", "api.limits.request-bytes=2048",
                "api.limits.concurrent-requests=1", "api.limits.requests-per-minute=1000"})
class ExternalBoundaryIntegrationTest {
    static HttpServer upstream;
    static final AtomicInteger calls = new AtomicInteger();
    static volatile java.util.concurrent.CountDownLatch entered;
    static volatile java.util.concurrent.CountDownLatch release;
    @Configuration @EnableAutoConfiguration
    @Import({SecurityConfig.class, ExceptionHandling.class, Probe.class})
    static class Config {
        @Bean ApiLimits limits() {
            ApiLimits p = new ApiLimits(); p.setFileBytes(100); p.setRequestBytes(2048);
            p.setRequestsPerMinute(1000); return p;
        }
        @Bean(name="multipartResolver")
        org.springframework.web.multipart.MultipartResolver multipartResolver(ApiLimits p) {
            return new Application().commonsMultipartResolver(p);
        }
        @Bean FilterRegistrationBean<it.csa.sinergia.api.filter.ApiLimitsFilter> limitsFilter(ApiLimits p) {
            return new Application().apiLimitsFilter(p);
        }
    }
    @RestController static class Probe {
        @GetMapping("/v1/api/hold") String hold() throws InterruptedException {
            entered.countDown();
            release.await(5, java.util.concurrent.TimeUnit.SECONDS);
            return "ok";
        }
        final ExternalRestTemplate transport = new ExternalRestTemplate(200, 100);
        @GetMapping("/v1/api/probe/{code}") Object get(@PathVariable int code) {
            return transport.getForObject("http://127.0.0.1:" + upstream.getAddress().getPort() + "/" + code, Map.class);
        }
        @PostMapping("/v1/api/upload") Map<String, Object> upload(@RequestParam("file") MultipartFile file) {
            return Map.of("size", file.getSize());
        }
        @PostMapping("/v1/api/json") Object json(@RequestBody Map<String,Object> body) { return body; }
        @GetMapping("/v1/api/unavailable") Object unavailable() {
            return transport.getForObject("http://127.0.0.1:1/", Map.class);
        }
    }
    @Autowired TestRestTemplate client;
    @Autowired ApiLimits limits;
    @org.springframework.boot.web.server.LocalServerPort int port;
    @MockBean(name="apiJwtDecoder") JwtDecoder decoder;
    @MockBean ExternalIdentityService identity;
    // Security beans not under test here: the context needs them to build the filter chain.
    @MockBean it.csa.sinergia.api.security.IntegrationCredentials integrationCredentials;
    @MockBean it.csa.sinergia.api.security.IntegrationTokenIssuer integrationTokenIssuer;
    @BeforeAll static void start() throws Exception {
        upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.setExecutor(java.util.concurrent.Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r); t.setDaemon(true); return t;
        }));
        upstream.createContext("/", exchange -> {
            calls.incrementAndGet();
            int status = Integer.parseInt(exchange.getRequestURI().getPath().substring(1));
            if (status == 504) {
                try { Thread.sleep(300); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            byte[] body = (status == 200 ? "not JSON" : "private token stacktrace").getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            try { exchange.getResponseBody().write(body); } finally { exchange.close(); }
        });
        upstream.start();
    }
    @AfterAll static void stop() { upstream.stop(0); }
    @BeforeEach void auth() {
        Jwt jwt = Jwt.withTokenValue("valid").header("alg", "RS256").subject("u")
                .claim("realm", "tenant").claim("preferred_username", "user")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
        when(decoder.decode("valid")).thenReturn(jwt);
        when(identity.resolve(jwt, null)).thenReturn(Map.of("tenantId","tenant", "username","user",
                "profileId","profile", "roleId","role", "groupId","group"));
    }
    HttpHeaders headers() { HttpHeaders h = new HttpHeaders(); h.setBearerAuth("valid"); return h; }
    ResponseEntity<String> get(String path) {
        return client.exchange(path, HttpMethod.GET, new HttpEntity<>(headers()), String.class);
    }
    @Test void preservesEveryDownstreamStatusWithoutLeakingBody() {
        for (int status : new int[]{400,401,403,404,409,412,413,422,429,500,502,503}) {
            ResponseEntity<String> response = get("/v1/api/probe/" + status);
            assertThat(response.getStatusCodeValue()).isEqualTo(status);
            assertThat(response.getBody()).contains("DOWNSTREAM_HTTP_" + status).doesNotContain("private", "stacktrace");
        }
    }
    @Test void distinguishesTimeoutUnavailableAndBadResponse() {
        assertThat(get("/v1/api/unavailable").getBody()).contains("DOWNSTREAM_UNAVAILABLE");
        assertThat(get("/v1/api/probe/200").getStatusCodeValue()).isEqualTo(502);
        int before = calls.get();
        ResponseEntity<String> timeout = get("/v1/api/probe/504");
        assertThat(timeout.getStatusCodeValue()).isEqualTo(504);
        assertThat(timeout.getBody()).contains("DOWNSTREAM_TIMEOUT");
        assertThat(calls.get() - before).isEqualTo(1);
    }
    ResponseEntity<String> upload(int size) {
        MultiValueMap<String,Object> form = new LinkedMultiValueMap<>();
        form.add("file", new org.springframework.core.io.ByteArrayResource(new byte[size]) {
            @Override public String getFilename() { return "sample.txt"; }
        });
        HttpHeaders h = headers(); h.setContentType(MediaType.MULTIPART_FORM_DATA);
        return client.postForEntity("/v1/api/upload", new HttpEntity<>(form,h), String.class);
    }
    @Test void acceptsSmallUploadAndRejectsFileAndAggregateOverflow() {
        assertThat(upload(50).getStatusCodeValue()).isEqualTo(200);
        assertThat(upload(101).getStatusCodeValue()).isEqualTo(413);
        assertThat(upload(3000).getBody()).contains("REQUEST_TOO_LARGE");
    }
    @Test void invalidJsonAndMissingPartAre400() {
        HttpHeaders h = headers(); h.setContentType(MediaType.APPLICATION_JSON);
        assertThat(client.postForEntity("/v1/api/json", new HttpEntity<>("{bad",h),String.class)
                .getStatusCodeValue()).isEqualTo(400);
        h.setContentType(MediaType.MULTIPART_FORM_DATA);
        MultiValueMap<String,Object> form = new LinkedMultiValueMap<>(); form.add("wrong", "value");
        assertThat(client.postForEntity("/v1/api/upload",new HttpEntity<>(form,h),String.class)
                .getStatusCodeValue()).isEqualTo(400);
    }
    @Test void stillRequiresBearer() {
        assertThat(client.getForEntity("/v1/api/probe/200",String.class).getStatusCodeValue()).isEqualTo(401);
    }
    java.net.http.HttpResponse<String> raw(String path, boolean chunked, int size) throws Exception {
        java.net.http.HttpRequest.BodyPublisher body = chunked
                ? java.net.http.HttpRequest.BodyPublishers.ofInputStream(() -> new java.io.ByteArrayInputStream(new byte[size]))
                : java.net.http.HttpRequest.BodyPublishers.ofByteArray(new byte[size]);
        return java.net.http.HttpClient.newHttpClient().send(
                java.net.http.HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/sinergia-api" + path))
                        .header("Content-Type","application/json").POST(body).build(),
                java.net.http.HttpResponse.BodyHandlers.ofString());
    }
    @Test void encodedAndCanonicalPathsCannotBypassBodyLimitsIncludingPublicLogin() throws Exception {
        for (String prefix : new String[]{"/v1/api", "/%761/api", "/v1/%61pi"}) {
            for (String endpoint : new String[]{"/authenticate/login/", "/json"}) {
                for (boolean chunked : new boolean[]{false,true}) {
                    assertThat(raw(prefix + endpoint,chunked,3000).statusCode()).isEqualTo(413);
                }
            }
        }
    }
    @Test void encodedPathsShareTheSameRateQuotaIncludingLogin() throws Exception {
        // Exhaust the common socket-address quota before checking every alias.
        raw("/v1/api/authenticate/login/",false,0);
        limits.setRequestsPerMinute(1);
        try {
            for (String path : new String[]{"/v1/api/authenticate/login/", "/%761/api/authenticate/login/",
                    "/v1/api/json", "/%761/api/json"}) {
                assertThat(raw(path,false,0).statusCode()).isEqualTo(429);
            }
        } finally { limits.setRequestsPerMinute(1000); }
    }
    @Test void encodedPathsCannotBypassConcurrencyCapacity() throws Exception {
        entered = new java.util.concurrent.CountDownLatch(1);
        release = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CompletableFuture<ResponseEntity<String>> pending =
                java.util.concurrent.CompletableFuture.supplyAsync(() -> get("/v1/api/hold"));
        try {
            assertThat(entered.await(3,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            for (String path : new String[]{"/v1/api/authenticate/login/", "/%761/api/authenticate/login/",
                    "/v1/api/json", "/%761/api/json"}) {
                assertThat(raw(path,false,0).statusCode()).isEqualTo(503);
            }
        } finally { release.countDown(); pending.get(5,java.util.concurrent.TimeUnit.SECONDS); }
    }
}