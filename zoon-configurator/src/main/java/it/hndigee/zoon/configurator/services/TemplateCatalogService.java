package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.TemplateCatalog;
import it.hndigee.zoon.configurator.model.dto.TemplateCatalogDTO;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_TEMPLATE_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface TemplateCatalogService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return TemplateCatalog
     */
    TemplateCatalog saveTemplateCatalog(TemplateCatalog objectBean, TemplateCatalogDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteTemplateCatalog(TemplateCatalog objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization   {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param templateName     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param templateLanguage {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return TemplateCatalog
     */
    TemplateCatalog getByIdOrganizationTemplateNameLanguageAndActive(Long idOrganization, String templateName, String templateLanguage);

}
