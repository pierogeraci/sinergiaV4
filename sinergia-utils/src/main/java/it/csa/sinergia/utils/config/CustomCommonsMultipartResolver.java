package it.csa.sinergia.utils.config;

import org.springframework.web.multipart.commons.CommonsMultipartResolver;

/**
 * CommonsMultipartResolver personalizzato per la gestione degli upload.
 */
public class CustomCommonsMultipartResolver extends CommonsMultipartResolver {

    public CustomCommonsMultipartResolver() {
        super();
    }
}
