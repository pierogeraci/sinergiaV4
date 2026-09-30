package it.hndigee.zoon.client_ui.filter;

import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.client_ui.utils.ConstantsParameters;
import it.hndigee.zoon.zoon_utils.exceptions.BadRequestException;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
public class RequestFilter implements Filter {

    @SneakyThrows
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws BadRequestException {
        HttpServletRequest httpServletRequest = (HttpServletRequest) request;
        int requestSize = httpServletRequest.getContentLength();
        long maxRequestSize = ConstantsParameters.MAX_REQUEST_SIZE;
        String requestURI = httpServletRequest.getRequestURI();
        if (requestURI.endsWith("/authenticate/login/")) {
            if (requestSize > maxRequestSize) {
                throw new BadRequestException(new Multilingual("La dimensione della richiesta supera il limite", "Request size exceeds the limit"));
            }
        }
        setRequestContext(httpServletRequest);
        chain.doFilter(request, response);

    }

    @Override
    public void destroy() {
    }

    @Override
    public void init(FilterConfig arg0) {
    }

    private void setRequestContext(HttpServletRequest httpServletRequest) {
        RequestContext context = RequestContext.getContext();
        context.setHeaderParameter(ConstantsParameters.TOKEN, httpServletRequest.getHeader(ConstantsParameters.HEADER_TOKEN));
        context.setHeaderParameter(ConstantsParameters.KEY_SESSION, httpServletRequest.getHeader(ConstantsParameters.HEADER_KEY_SESSION));
        context.setHeaderParameter(ConstantsParameters.BASE_URL, httpServletRequest.getHeader(ConstantsParameters.ORIGIN));
        context.setHeaderParameter(ConstantsParameters.DOMAIN_URL, httpServletRequest.getHeader(ConstantsParameters.DOMAIN_URL));
    }

}
