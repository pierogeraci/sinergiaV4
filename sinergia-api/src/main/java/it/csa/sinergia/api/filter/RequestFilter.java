package it.csa.sinergia.api.filter;

import it.csa.sinergia.api.utils.ConstantsParameters;
import it.csa.sinergia.utils.utils.RequestContext;
import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

/** Request-local transport context only: authentication belongs to the security chain. */
public class RequestFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        RequestContext.clear();
        try {
            HttpServletRequest http = (HttpServletRequest) request;
            RequestContext context = RequestContext.getContext();
            context.setHeaderParameter(ConstantsParameters.TOKEN, http.getHeader(ConstantsParameters.HEADER_TOKEN));
            context.setHeaderParameter(ConstantsParameters.BASE_URL, http.getHeader(ConstantsParameters.ORIGIN));
            // No technical-account login, keyApi bypass or caller-supplied legacy session.
            chain.doFilter(request, response);
        } finally {
            RequestContext.clear();
        }
    }
}