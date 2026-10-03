package it.csa.sinergia.communicator.interceptor;

import it.csa.sinergia.communicator.filter.RequestContext;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Slf4j
public class HeaderModifierInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        String transactionLog = RequestContext.getContext().getTxId();
        log.debug("transactionLog {}", transactionLog);
        request.getHeaders().add(RequestContext.REQUEST_HEADER_NAME, transactionLog);
        return execution.execute(request, body);
    }

}
