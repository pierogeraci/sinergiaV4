package it.csa.sinergia.configurator.repository;

import it.csa.sinergia.configurator.model.TemplateAttachment;
import it.csa.sinergia.configurator.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_TEMPLATE_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface TemplateAttachmentRepository extends BaseAbstractRepository<TemplateAttachment, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idTemplate {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<TemplateAttachment> getAllByIdTemplateEquals(Long idTemplate);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return TemplateAttachment
     */
    TemplateAttachment getById(Long id);

}
