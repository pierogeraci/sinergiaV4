package it.csa.sinergia.log.manager.interceptor;

import it.csa.sinergia.log.manager.filter.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;

import java.io.IOException;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Slf4j
public class HeaderModifierInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        String transactionLog = RequestContext.getContext().getTxId();
        //log.debug("transactionLog {}", transactionLog);
        request.getHeaders().add(RequestContext.REQUEST_HEADER_NAME, transactionLog);
        return execution.execute(request, body);
    }

}