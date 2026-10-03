package it.csa.sinergia.engine.infrastructure.jbpmn;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.engine.application.outputport.JbpmnOutputPort;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.infrastructure.exception.HttpExceptionTranslator;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import jakarta.ws.rs.WebApplicationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

@Component
@Slf4j
public class JbpmnAdapter implements JbpmnOutputPort {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final BusinessCentralClientFactory businessCentralClientFactory;

    // FIX (Piero Geraci): in modalità auth.mode=local Business Central non è disponibile
    // (è presente solo il KIE Server); la sincronizzazione utenti verso BC va saltata,
    // altrimenti POST /api/users fallisce sempre con TECHNICAL_ERROR_CREATING_USER.
    @org.springframework.beans.factory.annotation.Value("${auth.mode:keycloak}")
    private String authMode;

    public JbpmnAdapter(BusinessCentralClientFactory businessCentralClientFactory) {
        this.businessCentralClientFactory = businessCentralClientFactory;
    }

    @Override
    public void createUser(String newUserName, String tenantId) {

        // FIX (Piero Geraci): skip in local mode — nessun Business Central a cui sincronizzare l'utente
        if ("local".equalsIgnoreCase(authMode)) {
            log.info("[LocalMode] createUser su Business Central saltato per utente: {}", newUserName);
            return;
        }

        try {

            JbpmServerConfigDocument businessCentralConfig = businessCentralClientFactory.getClientForTenant(tenantId);

            HttpResponse<String> response;

            HttpClient httpClient = HttpClient.newHttpClient();
            String auth = buildAuthHeader(businessCentralConfig.getUsername(), businessCentralConfig.getPassword());
            String body = String.format("{\"name\": \"%s\"}", newUserName);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(businessCentralConfig.getUrl().concat("/users")))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Basic " + auth)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new WebApplicationException(response.body(), response.statusCode());
            }


        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex,
                    "JBPMN-ERROR: Error during user creation: " + newUserName
            );
        } catch (Exception ex) {
            throw new TechnicalException("Technical error during user creation", TECHNICAL_ERROR_CREATING_USER_ERROR_CODE, ex);
        }
    }

    @Override
    public void deleteUser(String userToDelete, String tenantId) {
        log.info("Deleting user {} from JBPMN", userToDelete);
        // FIX (Piero Geraci): skip in local mode — nessun Business Central (vedi createUser)
        if ("local".equalsIgnoreCase(authMode)) {
            log.info("[LocalMode] deleteUser su Business Central saltato per utente: {}", userToDelete);
            return;
        }
        try {
            HttpResponse<String> response;

            HttpClient httpClient = HttpClient.newHttpClient();
            JbpmServerConfigDocument businessCentralConfig = businessCentralClientFactory.getClientForTenant(tenantId);

            String auth = buildAuthHeader(businessCentralConfig.getUsername(), businessCentralConfig.getPassword());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(businessCentralConfig.getUrl().concat("users/").concat(userToDelete)))
                    .header("Authorization", "Basic " + auth)
                    .DELETE()
                    .build();

            log.info("Requesting DELETE to {}", request.uri());
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());


            if (response.statusCode() != 200) {
                throw new WebApplicationException(response.body(), response.statusCode());
            }

        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex,
                    "JBPMN-ERROR: Error during user deletion: " + userToDelete
            );
        } catch (Exception ex) {
            throw new TechnicalException("Technical error during user deletion", TECHNICAL_ERROR_DELETING_USER_ERROR_CODE, ex);
        }
    }

    @Override
    public List<String> getAllUsers(String tenantId) {
        try {
            HttpResponse<String> response;

            HttpClient httpClient = HttpClient.newHttpClient();
            JbpmServerConfigDocument businessCentralConfig = businessCentralClientFactory.getClientForTenant(tenantId);

            String auth = buildAuthHeader(businessCentralConfig.getUsername(), businessCentralConfig.getPassword());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(businessCentralConfig.getUrl().concat("/users")))
                    .header("Authorization", "Basic " + auth)
                    .GET()
                    .build();

            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());


            if (response.statusCode() != 200) {
                throw new WebApplicationException(response.body(), response.statusCode());
            }

            return Arrays.asList(objectMapper.readValue(response.body(), String[].class));

        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex,
                    "JBPMN-ERROR: Error retrieving user list"
            );
        } catch (Exception ex) {
            throw new TechnicalException("Technical error during user list retrieval", TECHNICAL_ERROR_RETRIEVING_USER_ERROR_CODE, ex);
        }
    }


    private String buildAuthHeader(String username, String password) {
        return Base64.getEncoder().encodeToString((username + ":" + password).getBytes());
    }
}