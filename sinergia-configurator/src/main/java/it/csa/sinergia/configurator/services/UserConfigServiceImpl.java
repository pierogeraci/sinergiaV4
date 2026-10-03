package it.csa.sinergia.configurator.services;

import it.csa.sinergia.configurator.model.UserConfig;
import it.csa.sinergia.configurator.model.dto.UserConfigDTO;
import it.csa.sinergia.configurator.repository.UserConfigRepository;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_USER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class UserConfigServiceImpl implements UserConfigService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public UserConfigServiceImpl(UserConfigRepository repository) {
        this.repository = repository;
    }

    private final UserConfigRepository repository;

    @Override
    public UserConfig saveUserConfig(UserConfig objectBean, UserConfigDTO objectDTO) {
        if (objectBean == null) {
            // Controllo che l'Utente che NON abbia già una configurazione così faccio UPDATE
            objectBean = this.getUserConfigByIdUserEquals(objectDTO.getIdUser());
            if (objectBean != null) {
                objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
            }
        }
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        return objectBean;
    }

    @Override
    public Boolean deleteUserConfig(UserConfig objectBean) {
        repository.deleteById(objectBean.getId());
        return Boolean.TRUE;
    }

    @Override
    public UserConfig getUserConfigByIdUserEquals(Long idUser) {
        return repository.getUserConfigByIdUserEquals(idUser);
    }

    private UserConfig setBeanFromDTO(UserConfig objectBean, UserConfigDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new UserConfig();
        }
        objectBean.setIdUser(objectDTO.getIdUser());
        objectBean.setApplicationLanguage(objectDTO.getApplicationLanguage());
        objectBean.setNotificationQuantityMax(objectDTO.getNotificationQuantityMax());
        objectBean.setNotificationQuantityValidity(objectDTO.getNotificationQuantityValidity());
        return objectBean;
    }

}
