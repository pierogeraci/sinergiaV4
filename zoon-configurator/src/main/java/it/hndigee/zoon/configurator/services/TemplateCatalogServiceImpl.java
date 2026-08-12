package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.TemplateCatalog;
import it.hndigee.zoon.configurator.model.dto.TemplateCatalogDTO;
import it.hndigee.zoon.configurator.repository.TemplateCatalogRepository;
import it.hndigee.zoon.configurator.utils.Constants;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_TEMPLATE_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class TemplateCatalogServiceImpl implements TemplateCatalogService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository                {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param templateAttachmentService {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public TemplateCatalogServiceImpl(TemplateCatalogRepository repository, TemplateAttachmentService templateAttachmentService) {
        this.repository = repository;
        this.templateAttachmentService = templateAttachmentService;
    }

    private final TemplateCatalogRepository repository;

    private final TemplateAttachmentService templateAttachmentService;

    @Override
    public TemplateCatalog saveTemplateCatalog(TemplateCatalog objectBean, TemplateCatalogDTO objectDTO) {
        if (objectBean == null) {
            // Controllo che l'Organizzazione NON abbia già un Template x questa tipologia/lingua così faccio UPDATE
            objectBean = this.getByIdOrganizationTemplateNameLanguageAndActive(objectDTO.getIdOrganization(), objectDTO.getTemplateName(), objectDTO.getTemplateLanguage());
            if (objectBean != null) {
                objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
            }
        }
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        return objectBean;
    }

    @Override
    public Boolean deleteTemplateCatalog(TemplateCatalog objectBean) {
        // Elimina l'associativa con gli allegati (CASCATE)
        repository.deleteById(objectBean.getId());
        return Boolean.TRUE;
    }

    @Override
    public TemplateCatalog getByIdOrganizationTemplateNameLanguageAndActive(Long idOrganization, String templateName, String templateLanguage) {
        TemplateCatalog objectBean = null;
        try {
            // Ricerco per l'Organizzazione se non trovo, provo ad usare quella di default
            objectBean = repository.getByIdOrganizationEqualsAndTemplateNameEqualsAndTemplateLanguageEqualsAndActiveEquals(idOrganization, templateName, templateLanguage, Constants.IS_ACTIVE.getValue());
        } catch (Exception ignored) {
        }
        if (objectBean == null) {
            // Ricerco per quella di default
            objectBean = repository.getByIdOrganizationIsNullAndTemplateNameEqualsAndTemplateLanguageEqualsAndActiveEquals(templateName, templateLanguage, Constants.IS_ACTIVE.getValue());
        }
        return objectBean;
    }

    private TemplateCatalog setBeanFromDTO(TemplateCatalog objectBean, TemplateCatalogDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new TemplateCatalog();
        }
        objectBean.setIdOrganization(objectDTO.getIdOrganization());
        objectBean.setActive(objectDTO.getActive());
        objectBean.setTemplate(objectDTO.getTemplate());
        objectBean.setTemplateSubject(objectDTO.getTemplateSubject());
        objectBean.setTemplateLanguage(objectDTO.getTemplateLanguage());
        objectBean.setTemplateName(objectDTO.getTemplateName());
        return objectBean;
    }

}
