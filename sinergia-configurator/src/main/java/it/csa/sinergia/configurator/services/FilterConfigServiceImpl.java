package it.csa.sinergia.configurator.services;

import it.csa.sinergia.configurator.model.FilterConfig;
import it.csa.sinergia.configurator.model.FilterData;
import it.csa.sinergia.configurator.model.dto.FilterConfigDTO;
import it.csa.sinergia.configurator.repository.FilterConfigRepository;
import it.csa.sinergia.configurator.utils.Constants;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsParameters;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_FILTER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class FilterConfigServiceImpl implements FilterConfigService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public FilterConfigServiceImpl(FilterConfigRepository repository) {
        this.repository = repository;
    }

    private final FilterConfigRepository repository;

    @Override
    public FilterConfig saveFilterConfig(FilterConfig objectBean, FilterConfigDTO objectDTO) {
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        return objectBean;
    }

    @Override
    public Boolean deleteFilterConfig(FilterConfig objectBean) {
        repository.deleteById(objectBean.getId());
        return Boolean.TRUE;
    }

    @Override
    public List<FilterConfig> findFilterConfigsActiveByOrganizzation(String idOrganization) {
        List<FilterConfig> filterConfigActiveList = new ArrayList<>();
        List<FilterConfig> filterConfigList = null;
        if (idOrganization != null && Long.parseLong(idOrganization) > 0) {
            // Prendo i filtri personalizzati per l'Organizzazione
            filterConfigList = repository.getAllByIdOrganizationEqualsAndActiveEqualsOrderById(Long.parseLong(idOrganization), Constants.IS_ACTIVE.getValue());
            if (ObjectUtils.isEmpty(filterConfigList)) {
                // Se NON esistono filtri per l'Organizzazione, prendo i filtri registrati di DEFAULT
                filterConfigList = repository.getAllByIdOrganizationIsNullAndActiveEquals(Constants.IS_ACTIVE.getValue());
            }
        }
        if (filterConfigList != null) {
            for (FilterConfig filterConfig : filterConfigList) {
                // Controllo se la tipologia è COMBOBOX che abbia un filtro con key=0 (Default) se no imposto uno di Default
                if (filterConfig.getType().equalsIgnoreCase(ConstantsParameters.TYPE_COMBOBOX)
                        && filterConfig.getFilterDataList() != null
                        && !filterConfig.getFilterDataList().isEmpty()) {
                    boolean foundDefault = Boolean.FALSE;
                    List<FilterData> filterDataList = filterConfig.getFilterDataList();
                    for (FilterData filterData : filterDataList) {
                        if (filterData.getFilterDataCatalog().getKey().equalsIgnoreCase(Constants.NOT_ACTIVE.getValue())) {
                            foundDefault = Boolean.TRUE;
                            break;
                        }
                    }
                    if (!foundDefault) {
                        FilterData filterDataDefault = filterDataList.get(0);
                        filterDataList.remove(0);
                        filterDataDefault.getFilterDataCatalog().setKey(Constants.NOT_ACTIVE.getValue());
                        filterDataList.add(0, filterDataDefault);
                        filterConfig.setFilterDataList(filterDataList);
                    }
                }
                filterConfigActiveList.add(filterConfig);
            }
            // Ordino i dati
            filterConfigActiveList.sort(new FilterConfig());
        }
        return filterConfigActiveList;
    }

    private FilterConfig setBeanFromDTO(FilterConfig objectBean, FilterConfigDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new FilterConfig();
        }
        objectBean.setIdOrganization(objectDTO.getIdOrganization());
        objectBean.setFilterName(objectDTO.getFilterName());
        objectBean.setActive(objectDTO.getActive());
        objectBean.setGrouped(objectDTO.getGrouped());
        objectBean.setLabelMultilingual(objectDTO.getLabelMultilingual());
        objectBean.setOrder(objectDTO.getOrder());
        objectBean.setRsql(objectDTO.getRsql());
        objectBean.setType(objectDTO.getType());
        return objectBean;
    }

}
