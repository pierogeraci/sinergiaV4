package it.csa.sinergia.configurator.repository;

import it.csa.sinergia.configurator.model.TemplateCatalog;
import it.csa.sinergia.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_TEMPLATE_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface TemplateCatalogRepository extends BaseAbstractRepository<TemplateCatalog, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization   {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param templateName     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param templateLanguage {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param active           {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return TemplateCatalog
     */
    TemplateCatalog getByIdOrganizationEqualsAndTemplateNameEqualsAndTemplateLanguageEqualsAndActiveEquals(Long idOrganization, String templateName, String templateLanguage, String active);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param templateName     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param templateLanguage {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param active           {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return TemplateCatalog
     */
    TemplateCatalog getByIdOrganizationIsNullAndTemplateNameEqualsAndTemplateLanguageEqualsAndActiveEquals(String templateName, String templateLanguage, String active);

}
