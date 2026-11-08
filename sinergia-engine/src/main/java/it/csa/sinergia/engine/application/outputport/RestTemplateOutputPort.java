package it.csa.sinergia.engine.application.outputport;

import org.springframework.http.ResponseEntity;

import java.util.Map;

public interface RestTemplateOutputPort {
    <T> ResponseEntity<T> post(String serviceUrl, Map<String, String> headers, Object requestBody, Class<T> responseType);

    <T> ResponseEntity<T> get(String serviceUrl, Class<T> responseType, Map<String, String> headers);

    <T> ResponseEntity<T> put(String serviceUrl, Map<String, String> headers, Object requestBody, Class<T> responseType);

    ResponseEntity<Void> delete(String serviceUrl, Map<String, String> headers);

}
