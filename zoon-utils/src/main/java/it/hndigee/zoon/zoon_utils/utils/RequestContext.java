package it.hndigee.zoon.zoon_utils.utils;

import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;

import java.util.HashMap;
import java.util.Map;

public class RequestContext {

    private static final ThreadLocal<RequestContext> CONTEXT = ThreadLocal.withInitial(RequestContext::new);

    private final Map<String, String> parameters = new HashMap<>();
    private AuthInfoDTO authInfo;
    private FrameworkServerConfigDTO frameworkServerConfig;

    public static RequestContext getContext() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }

    public void setHeaderParameter(String key, String value) {
        if (key != null) parameters.put(key, value);
    }

    public String getHeaderParameter(String key) {
        return parameters.get(key);
    }

    public AuthInfoDTO getAuthInfo() { return authInfo; }
    public void setAuthInfo(AuthInfoDTO authInfo) { this.authInfo = authInfo; }

    public FrameworkServerConfigDTO getFrameworkServerConfig() { return frameworkServerConfig; }
    public void setFrameworkServerConfig(FrameworkServerConfigDTO dto) { this.frameworkServerConfig = dto; }
}
