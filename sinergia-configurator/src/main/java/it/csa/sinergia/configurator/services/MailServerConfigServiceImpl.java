package it.csa.sinergia.configurator.services;

import it.csa.sinergia.configurator.model.MailServerConfig;
import it.csa.sinergia.configurator.model.dto.MailServerConfigDTO;
import it.csa.sinergia.configurator.repository.MailServerConfigRepository;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsParameters;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_CONFIG_MAIL_SERVER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class MailServerConfigServiceImpl implements MailServerConfigService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public MailServerConfigServiceImpl(MailServerConfigRepository repository) {
        this.repository = repository;
    }

    private final MailServerConfigRepository repository;

    @Override
    public MailServerConfig saveConfigMailServer(MailServerConfig objectBean, MailServerConfigDTO objectDTO) {
        if (objectBean == null) {
            // Controllo che l'Organizzazione NON abbia già una configurazione x questa tipologia d'invio così faccio UPDATE
            objectBean = this.getMailServerConfigByOrganizationAndSenderTypeAndTypeConfig(objectDTO.getIdOrganization(), objectDTO.getSenderTypeConfig(), objectDTO.getTypeConfig());
            if (objectBean != null) {
                objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
            }
        }
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        return objectBean;
    }

    @Override
    public Boolean deleteConfigMailServer(MailServerConfig objectBean) {
        repository.deleteById(objectBean.getId());
        return Boolean.TRUE;
    }

    @Override
    public MailServerConfig getMailServerConfigByOrganizationAndSenderTypeAndTypeConfig(Long idOrganization, String senderTypeConfig, String typeConfig) {
        MailServerConfig objectBean;
        // Ricerco per l'Organizzazione se non trovo, provo ad usare quella di default
        objectBean = repository.getMailServerConfigByIdOrganizationEqualsAndSenderTypeConfigEqualsAndTypeConfigEquals(idOrganization, senderTypeConfig, typeConfig);
        if (objectBean == null) {
            // Ricerco per quella di default
            objectBean = repository.getMailServerConfigByIdOrganizationIsNullAndSenderTypeConfigEqualsAndTypeConfigEquals(senderTypeConfig, typeConfig);
            if (objectBean == null) {
                // Ricerco per quella di default e generico "ALL" per tipologia di config
                objectBean = repository.getMailServerConfigByIdOrganizationIsNullAndSenderTypeConfigEqualsAndTypeConfigEquals(senderTypeConfig, ConstantsParameters.ALL);
            }
            if (objectBean == null) {
                // Ricerco per quella di default e generico "ALL" per tipologia di config ed anche per tipologia di Invio
                objectBean = repository.getMailServerConfigByIdOrganizationIsNullAndSenderTypeConfigEqualsAndTypeConfigEquals(ConstantsParameters.ALL, ConstantsParameters.ALL);
            }
        }
        return objectBean;
    }

    private MailServerConfig setBeanFromDTO(MailServerConfig objectBean, MailServerConfigDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new MailServerConfig();
        }
        objectBean.setIdOrganization(objectDTO.getIdOrganization());
        objectBean.setActiveTls(objectDTO.getActiveTls());
        objectBean.setMailAddressSender(objectDTO.getMailAddressSender());
        objectBean.setPassword(objectDTO.getPassword());
        objectBean.setSenderServer(objectDTO.getSenderServer());
        objectBean.setSenderTypeConfig(objectDTO.getSenderTypeConfig());
        objectBean.setServerOutputAddressName(objectDTO.getServerOutputAddressName());
        objectBean.setServerOutputPort(objectDTO.getServerOutputPort());
        objectBean.setTypeConfig(objectDTO.getTypeConfig());
        objectBean.setUsername(objectDTO.getUsername());
        objectBean.setActive(objectDTO.getActive());
        return objectBean;
    }
}
