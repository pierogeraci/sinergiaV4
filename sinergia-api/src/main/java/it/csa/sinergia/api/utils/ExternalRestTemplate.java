package it.csa.sinergia.api.utils;

import it.csa.sinergia.api.security.ApiAccessFailure;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.*;
import java.net.URI;
import java.net.SocketTimeoutException;

/** One attempt only. Never expose upstream bodies, URLs or exception messages. */
public class ExternalRestTemplate extends RestTemplate {
    public ExternalRestTemplate(int connectTimeout, int readTimeout) {
        if (connectTimeout <= 0 || readTimeout <= 0) throw new IllegalArgumentException("Timeouts must be positive");
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory() {
            @Override
            protected void prepareConnection(java.net.HttpURLConnection connection, String method)
                    throws java.io.IOException {
                super.prepareConnection(connection, method);
                connection.setInstanceFollowRedirects(false);
            }
        };
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        setRequestFactory(factory);
        setErrorHandler(new org.springframework.web.client.ResponseErrorHandler() {
            public boolean hasError(org.springframework.http.client.ClientHttpResponse response)
                    throws java.io.IOException { return response.getRawStatusCode() >= 300; }
            public void handleError(org.springframework.http.client.ClientHttpResponse response)
                    throws java.io.IOException {
                int status = response.getRawStatusCode();
                throw new ApiAccessFailure(status >= 400 && status <= 599 ? status : 502,
                        status >= 400 && status <= 599 ? "DOWNSTREAM_HTTP_" + status : "DOWNSTREAM_INVALID_RESPONSE");
            }
        });
    }

    @Override
    protected <T> T doExecute(URI url, HttpMethod method, RequestCallback callback, ResponseExtractor<T> extractor) {
        try {
            return super.doExecute(url, method, callback, extractor);
        } catch (ResourceAccessException ex) {
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof SocketTimeoutException)
                    throw new ApiAccessFailure(504, "DOWNSTREAM_TIMEOUT");
            }
            throw new ApiAccessFailure(503, "DOWNSTREAM_UNAVAILABLE");
        } catch (RestClientException ex) {
            throw new ApiAccessFailure(502, "DOWNSTREAM_INVALID_RESPONSE");
        }
    }
}