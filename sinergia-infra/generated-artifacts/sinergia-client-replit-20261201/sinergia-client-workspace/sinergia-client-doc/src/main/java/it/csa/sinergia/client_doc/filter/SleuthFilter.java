package it.csa.sinergia.client_doc.filter;

import brave.Span;
import brave.Tracer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.GenericFilterBean;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
class SleuthFilter extends GenericFilterBean {

    private final Tracer tracer;

    @Value("${headers.traceid}")
    private String traceIdHeaderName;

    SleuthFilter(Tracer tracer) {
        this.tracer = tracer;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        Span currentSpan = this.tracer.currentSpan();
        if (currentSpan != null) {
            HttpServletResponse httpServletResponse = (HttpServletResponse) response;
            httpServletResponse.addHeader(traceIdHeaderName, currentSpan.context().traceIdString());
        }
        chain.doFilter(request, response);
    }

}
