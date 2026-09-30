package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.FilterDataCatalog;
import it.hndigee.zoon.configurator.model.dto.FilterDataCatalogDTO;
import it.hndigee.zoon.configurator.repository.FilterDataCatalogRepository;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_FILTER_DATA_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class FilterDataCatalogServiceImpl implements FilterDataCatalogService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public FilterDataCatalogServiceImpl(FilterDataCatalogRepository repository) {
        this.repository = repository;
    }

    private final FilterDataCatalogRepository repository;

    @Override
    public FilterDataCatalog saveFilterDataCatalog(FilterDataCatalog objectBean, FilterDataCatalogDTO objectDTO) {
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        return objectBean;
    }

    @Override
    public Boolean deleteFilterDataCatalog(FilterDataCatalog objectBean) {
        repository.deleteById(objectBean.getId());
        return Boolean.TRUE;
    }

    @Override
    public FilterDataCatalog findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    private FilterDataCatalog setBeanFromDTO(FilterDataCatalog objectBean, FilterDataCatalogDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new FilterDataCatalog();
        }
        objectBean.setKey(objectDTO.getKey());
        objectBean.setActive(objectDTO.getActive());
        objectBean.setSelected(objectDTO.getSelected());
        objectBean.setLabelDataMultilingual(objectDTO.getLabelDataMultilingual());
        objectBean.setRsql(objectDTO.getRsql());
        return objectBean;
    }

}
