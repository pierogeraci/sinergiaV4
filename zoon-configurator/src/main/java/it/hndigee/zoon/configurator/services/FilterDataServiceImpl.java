package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.FilterData;
import it.hndigee.zoon.configurator.repository.FilterDataRepository;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_FILTER_DATA}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class FilterDataServiceImpl implements FilterDataService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public FilterDataServiceImpl(FilterDataRepository repository) {
        this.repository = repository;
    }

    private final FilterDataRepository repository;

    @Override
    public FilterData saveFilterData(FilterData objectBean) {
        objectBean = repository.save(objectBean);
        return objectBean;
    }

    @Override
    public Boolean deleteFilterData(FilterData objectBean) {
        repository.delete(objectBean);
        return Boolean.TRUE;
    }

    @Override
    public FilterData getFilterDataByIdFilterConfigEqualsAndIdFilterDataCatalogEquals(Long idFilterConfig, Long idFilterDataCatalog) {
        return repository.getFilterDataByIdFilterConfigEqualsAndIdFilterDataCatalogEquals(idFilterConfig, idFilterDataCatalog);
    }

}
