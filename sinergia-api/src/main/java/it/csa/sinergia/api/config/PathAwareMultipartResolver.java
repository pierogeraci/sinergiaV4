package it.csa.sinergia.api.config;

import it.csa.sinergia.api.security.IntegrationCredentials;
import it.csa.sinergia.utils.config.CustomCommonsMultipartResolver;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.multipart.MultipartResolver;

import javax.servlet.http.HttpServletRequest;

/**
 * Multipart limits per endpoint. The API-rule endpoint accepts files up to
 * {@code api.limits.rule-file-bytes} (100 MiB), spooled to a temporary file and removed at the end
 * of the request; every other endpoint keeps the general limits.
 */
public class PathAwareMultipartResolver implements MultipartResolver {

    private final CustomCommonsMultipartResolver general = new CustomCommonsMultipartResolver();
    private final CustomCommonsMultipartResolver rules = new CustomCommonsMultipartResolver();

    public PathAwareMultipartResolver(ApiLimits limits) {
        general.setMaxUploadSize(limits.getRequestBytes());
        general.setMaxUploadSizePerFile(limits.getFileBytes());
        rules.setMaxUploadSize(limits.getRuleRequestBytes());
        rules.setMaxUploadSizePerFile(limits.getRuleFileBytes());
        // Anything above 64 KiB goes to disk: a 100 MiB upload never sits in the heap.
        rules.setMaxInMemorySize(64 * 1024);
    }

    private CustomCommonsMultipartResolver select(HttpServletRequest request) {
        return IntegrationCredentials.ruleName(request.getServletPath()) != null ? rules : general;
    }

    @Override
    public boolean isMultipart(HttpServletRequest request) {
        return select(request).isMultipart(request);
    }

    @Override
    public MultipartHttpServletRequest resolveMultipart(HttpServletRequest request) throws MultipartException {
        return select(request).resolveMultipart(request);
    }

    @Override
    public void cleanupMultipart(MultipartHttpServletRequest request) {
        select(request).cleanupMultipart(request);
    }
}
