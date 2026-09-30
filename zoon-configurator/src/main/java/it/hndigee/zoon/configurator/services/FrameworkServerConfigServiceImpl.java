package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.FrameworkServerConfig;
import it.hndigee.zoon.configurator.model.dto.FrameworkServerConfigDTO;
import it.hndigee.zoon.configurator.repository.FrameworkServerConfigRepository;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ProtectionUtils;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_FRAMEWORK_SERVER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class FrameworkServerConfigServiceImpl implements FrameworkServerConfigService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public FrameworkServerConfigServiceImpl(FrameworkServerConfigRepository repository) {
        this.repository = repository;
    }

    private final FrameworkServerConfigRepository repository;

    @Override
    public List<FrameworkServerConfig> getAllFrameworkConfig() {
        return repository.findAll();
    }

    @Override
    public FrameworkServerConfig saveFrameworkServerConfig(FrameworkServerConfig objectBean, FrameworkServerConfigDTO objectDTO) {
        if (objectBean == null) {
            // Controllo che l'Organizzazione NON abbia già una configurazione così aggiorno i dati (anche se è quella di DEFAULT)
            // perché NON si possono inserire più di una configurazione per Organizzazione o di DEFAULT
            objectBean = repository.getFrameworkServerConfigByIdOrganizationEquals(objectDTO.getIdOrganization());
            if (objectBean != null) {
                objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
            }
        }
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        return objectBean;
    }

    @Override
    public Boolean deleteFrameworkServerConfig(FrameworkServerConfig objectBean) {
        repository.deleteById(objectBean.getId());
        return Boolean.TRUE;
    }

    @Override
    public FrameworkServerConfig getFrameworkServerConfigByIdOrganization(Long idOrganization) {
        FrameworkServerConfig frameworkServerConfig;
        frameworkServerConfig = repository.getFrameworkServerConfigByIdOrganizationEquals(idOrganization);
        if (frameworkServerConfig == null) {
            throw new NotFoundException();
        }
        return frameworkServerConfig;
    }

    @Override
    public FrameworkServerConfig getFrameworkServerConfigByDomainUrl(String domainUrl) {
        FrameworkServerConfig frameworkServerConfig;
        frameworkServerConfig = repository.getFrameworkServerConfigByDomainUrlEquals(domainUrl);
        if (frameworkServerConfig == null) {
            throw new NotFoundException();
        }
        return frameworkServerConfig;
    }

    private FrameworkServerConfig setBeanFromDTO(FrameworkServerConfig objectBean, FrameworkServerConfigDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new FrameworkServerConfig();
        }
        objectBean.setIdOrganization(objectDTO.getIdOrganization());
        objectBean.setPasswordAdmin(ProtectionUtils.criptaAES(objectDTO.getPasswordAdmin()));
        objectBean.setServerNameAddress(objectDTO.getServerNameAddress());
        objectBean.setServerPort(objectDTO.getServerPort());
        objectBean.setUsernameAdmin(objectDTO.getUsernameAdmin());
        objectBean.setDomainUrl(objectBean.getDomainUrl());
        objectBean.setWebUrl(objectDTO.getWebUrl());
        return objectBean;
    }

}
