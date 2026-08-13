package it.hndigee.zoonengine.infrastructure.rest.controller;

import it.hndigee.zoonengine.infrastructure.security.LocalJwtGenerator;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Endpoint di login locale per admin-ui (auth.mode=local).
 * Percorso /public/local-auth/login è già in permitAll nel SecurityConfig.
 */
@Slf4j
@RestController
@RequestMapping("/public/local-auth")
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalAuthController {

    @Autowired
    private LocalJwtGenerator jwtGenerator;

    @Autowired
    private RestTemplate restTemplate;

    @Value("${microservice.user-manager:http://localhost:8082}")
    private String userManagerUrl;

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
        private String realm;
    }

    @Data
    public static class LoginResponse {
        private String accessToken;
        private String message;
        private boolean success;

        static LoginResponse ok(String token) {
            LoginResponse r = new LoginResponse();
            r.setSuccess(true);
            r.setAccessToken(token);
            return r;
        }

        static LoginResponse fail(String msg) {
            LoginResponse r = new LoginResponse();
            r.setSuccess(false);
            r.setMessage(msg);
            return r;
        }
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        if (request.getUsername() == null || request.getPassword() == null) {
            return ResponseEntity.badRequest().body(LoginResponse.fail("Username e password obbligatori"));
        }
        String realm = request.getRealm() != null ? request.getRealm() : "master";

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, String> body = Map.of(
                    "username", request.getUsername(),
                    "password", request.getPassword());
            HttpEntity<Map<String, String>> req = new HttpEntity<>(body, headers);

            ResponseEntity<Map> resp = restTemplate.exchange(
                    userManagerUrl + "/zoon-user-manager/api/internal/local-auth/verify",
                    HttpMethod.POST, req, Map.class);

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                Map<?, ?> v       = resp.getBody();
                String userId     = (String) v.get("userId");
                String username   = (String) v.get("username");
                String email      = v.containsKey("email") ? (String) v.get("email") : "";
                String token      = jwtGenerator.generate(userId, username, email,
                        realm, List.of(), List.of());
                log.info("[LocalAuth] Login OK: {}", username);
                return ResponseEntity.ok(LoginResponse.ok(token));
            }
        } catch (Exception e) {
            log.warn("[LocalAuth] Verifica credenziali fallita: {}", e.getMessage());
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(LoginResponse.fail("Credenziali non valide"));
    }
}
