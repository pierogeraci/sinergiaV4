package it.hndigee.zoon.user.manager.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.Utils;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.ObjectUtils;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
public class RequestFilter implements Filter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpServletRequest = (HttpServletRequest) request;
        RequestContext context = RequestContext.getContext();
        String auth = Utils.getDecodedHeaderParameterValue(httpServletRequest, AuthInfoDTO.class.getSimpleName());
        if (!ObjectUtils.isEmpty(auth)) {
            AuthInfoDTO authInfoDTO = objectMapper.readValue(auth, AuthInfoDTO.class);
            context.setAuthInfo(authInfoDTO);
        }
        String frameworkServerConfig = Utils.getDecodedHeaderParameterValue(httpServletRequest, FrameworkServerConfigDTO.class.getSimpleName());
        if (!ObjectUtils.isEmpty(frameworkServerConfig)) {
            FrameworkServerConfigDTO frameworkServerConfigDTO = objectMapper.readValue(frameworkServerConfig, FrameworkServerConfigDTO.class);
            context.setFrameworkServerConfig(frameworkServerConfigDTO);
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }

    @Override
    public void init(FilterConfig arg0) {
    }

}
