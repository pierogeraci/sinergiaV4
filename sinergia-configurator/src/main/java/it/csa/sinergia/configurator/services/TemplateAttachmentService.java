package it.csa.sinergia.configurator.services;

import it.csa.sinergia.configurator.model.TemplateAttachment;
import it.csa.sinergia.configurator.model.dto.TemplateAttachmentDTO;
import it.csa.sinergia.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_TEMPLATE_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface TemplateAttachmentService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return FilterConfig
     */
    TemplateAttachment saveTemplateAttachment(TemplateAttachment objectBean, TemplateAttachmentDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteTemplateAttachment(TemplateAttachment objectBean);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idTemplate {@value ConstantsDoc#DOC_USED_ID_TEMPLATE}
     * @return Boolean
     */
    Boolean deleteTemplateAttachmentByIdTemplate(Long idTemplate);

}
