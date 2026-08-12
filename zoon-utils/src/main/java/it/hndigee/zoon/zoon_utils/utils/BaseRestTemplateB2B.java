package it.hndigee.zoon.zoon_utils.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;

/**
 * Classe base per le chiamate REST B2B tra microservizi Zoon.
 * Le sottoclassi implementano {@link #getHttpHeaders} per aggiungere header specifici.
 */
public abstract class BaseRestTemplateB2B {

    @Autowired
    protected RestTemplate restTemplate;

    protected BaseRestTemplateB2B() {}

    /**
     * Costruisce gli HttpHeaders per la richiesta, aggiungendo token e contesto.
     * Accetta null come argomenti.
     */
    protected abstract HttpHeaders getHttpHeaders(HttpHeaders requestHeaders, BaseConstantsUrl baseConstantsUrl);

    // ═══════════════════════════════════════════════════════════════════
    // GET
    // ═══════════════════════════════════════════════════════════════════

    /** GET (url, headers, responseType) — senza queryParams */
    public <T> T getForObject(BaseConstantsUrl url,
                              HttpHeaders headers,
                              Class<T> responseType) {
        return getForObject(url, headers, null, null, responseType);
    }

    /** GET (url, headers, ignored, queryParams, responseType) — con queryParams */
    public <T> T getForObject(BaseConstantsUrl url,
                              HttpHeaders headers,
                              Object ignored,
                              Map<String, Object> queryParams,
                              Class<T> responseType) {
        HttpHeaders h = getHttpHeaders(headers != null ? headers : new HttpHeaders(), url);
        URI uri = buildUri(url.getFullUrl(), queryParams);
        ResponseEntity<T> resp = restTemplate.exchange(uri, HttpMethod.GET, new HttpEntity<>(h), responseType);
        return resp.getBody();
    }

    // ═══════════════════════════════════════════════════════════════════
    // POST
    // ═══════════════════════════════════════════════════════════════════

    /** POST (url, body, headers, responseType) — senza queryParams */
    public <T> T postForObject(BaseConstantsUrl url,
                               Object body,
                               HttpHeaders headers,
                               Class<T> responseType) {
        return postForObject(url, body, headers, null, null, responseType);
    }

    /** POST (url, body, headers, ignored, queryParams, responseType) — con queryParams */
    public <T> T postForObject(BaseConstantsUrl url,
                               Object body,
                               HttpHeaders headers,
                               Object ignored,
                               Map<String, Object> queryParams,
                               Class<T> responseType) {
        HttpHeaders h = getHttpHeaders(headers != null ? headers : new HttpHeaders(), url);
        URI uri = buildUri(url.getFullUrl(), queryParams);
        ResponseEntity<T> resp = restTemplate.exchange(uri, HttpMethod.POST, new HttpEntity<>(body, h), responseType);
        return resp.getBody();
    }

    // ═══════════════════════════════════════════════════════════════════
    // PUT
    // ═══════════════════════════════════════════════════════════════════

    /** PUT (url, body, headers, responseType) — senza queryParams */
    public <T> T putForObject(BaseConstantsUrl url,
                              Object body,
                              HttpHeaders headers,
                              Class<T> responseType) {
        return putForObject(url, body, headers, null, null, responseType);
    }

    /** PUT (url, body, headers, ignored, queryParams, responseType) — con queryParams */
    public <T> T putForObject(BaseConstantsUrl url,
                              Object body,
                              HttpHeaders headers,
                              Object ignored,
                              Map<String, Object> queryParams,
                              Class<T> responseType) {
        HttpHeaders h = getHttpHeaders(headers != null ? headers : new HttpHeaders(), url);
        URI uri = buildUri(url.getFullUrl(), queryParams);
        ResponseEntity<T> resp = restTemplate.exchange(uri, HttpMethod.PUT, new HttpEntity<>(body, h), responseType);
        return resp.getBody();
    }

    // ═══════════════════════════════════════════════════════════════════
    // DELETE
    // ═══════════════════════════════════════════════════════════════════

    /** DELETE senza risposta */
    public void deleteForObject(BaseConstantsUrl url, HttpHeaders headers) {
        deleteForObject(url, headers, null, null, Void.class);
    }

    /** DELETE con risposta (url, headers, responseType) — senza queryParams */
    public <T> T deleteForObject(BaseConstantsUrl url, HttpHeaders headers, Class<T> responseType) {
        return deleteForObject(url, headers, null, null, responseType);
    }

    /** DELETE con risposta (url, headers, ignored, queryParams, responseType) */
    public <T> T deleteForObject(BaseConstantsUrl url,
                                 HttpHeaders headers,
                                 Object ignored,
                                 Map<String, Object> queryParams,
                                 Class<T> responseType) {
        HttpHeaders h = getHttpHeaders(headers != null ? headers : new HttpHeaders(), url);
        URI uri = buildUri(url.getFullUrl(), queryParams);
        ResponseEntity<T> resp = restTemplate.exchange(uri, HttpMethod.DELETE, new HttpEntity<>(h), responseType);
        return resp.getBody();
    }

    // ═══════════════════════════════════════════════════════════════════
    // EXCHANGE generico
    // ═══════════════════════════════════════════════════════════════════

    public <T> ResponseEntity<T> exchange(String url,
                                          HttpMethod method,
                                          Object body,
                                          Class<T> responseType,
                                          BaseConstantsUrl constantsUrl,
                                          Object... uriVariables) {
        HttpHeaders h = getHttpHeaders(new HttpHeaders(), constantsUrl);
        return restTemplate.exchange(url, method, new HttpEntity<>(body, h), responseType, uriVariables);
    }

    public <T> ResponseEntity<T> exchange(String url,
                                          HttpMethod method,
                                          Object body,
                                          ParameterizedTypeReference<T> responseType,
                                          BaseConstantsUrl constantsUrl,
                                          Object... uriVariables) {
        HttpHeaders h = getHttpHeaders(new HttpHeaders(), constantsUrl);
        return restTemplate.exchange(url, method, new HttpEntity<>(body, h), responseType, uriVariables);
    }

    // ═══════════════════════════════════════════════════════════════════
    // Utility
    // ═══════════════════════════════════════════════════════════════════

    private URI buildUri(String baseUrl, Map<String, Object> queryParams) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl);
        if (queryParams != null) {
            queryParams.forEach((k, v) -> {
                if (v != null) builder.queryParam(k, v);
            });
        }
        return builder.build().toUri();
    }
}
