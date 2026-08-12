package it.hndigee.zoon.log.manager.filter;

import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Slf4j
public class RequestFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpServletRequest = (HttpServletRequest) request;
        String txId = httpServletRequest.getHeader(RequestContext.REQUEST_HEADER_NAME);
        txId = Optional.ofNullable(txId).orElseGet(() -> {
            String t = String.valueOf(UUID.randomUUID());
            //log.debug("Transactionlog = null, creato uno nuovo {}", t);
            return t;
        });
        RequestContext.getContext().settxId(txId);
        MDC.put(RequestContext.REQUEST_HEADER_NAME, txId);
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }

    @Override
    public void init(FilterConfig arg0) throws ServletException {
    }

}
