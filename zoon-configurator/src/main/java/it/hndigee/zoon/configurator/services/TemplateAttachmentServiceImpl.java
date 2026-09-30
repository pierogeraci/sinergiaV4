package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.TemplateAttachment;
import it.hndigee.zoon.configurator.model.dto.TemplateAttachmentDTO;
import it.hndigee.zoon.configurator.repository.TemplateAttachmentRepository;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_TEMPLATE_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class TemplateAttachmentServiceImpl implements TemplateAttachmentService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public TemplateAttachmentServiceImpl(TemplateAttachmentRepository repository) {
        this.repository = repository;
    }

    private final TemplateAttachmentRepository repository;

    @Override
    public TemplateAttachment saveTemplateAttachment(TemplateAttachment objectBean, TemplateAttachmentDTO objectDTO) {
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        return objectBean;
    }

    @Override
    public Boolean deleteTemplateAttachment(TemplateAttachment objectBean) {
        repository.deleteById(objectBean.getId());
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteTemplateAttachmentByIdTemplate(Long idTemplate) {
        List<TemplateAttachment> templateAttachmentList = repository.getAllByIdTemplateEquals(idTemplate);
        for (TemplateAttachment templateAttachment : templateAttachmentList) {
            this.deleteTemplateAttachment(templateAttachment);
        }
        return Boolean.TRUE;
    }

    private TemplateAttachment setBeanFromDTO(TemplateAttachment objectBean, TemplateAttachmentDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new TemplateAttachment();
        }
        objectBean.setFile(objectDTO.getFile());
        objectBean.setName(objectDTO.getName());
        objectBean.setIdTemplate(objectDTO.getIdTemplate());
        return objectBean;
    }

}
