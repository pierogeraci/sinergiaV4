package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.LocalizationsDescriptor;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.OthersToDoChartDTO;

import java.util.List;
import java.util.Map;

public interface UtilityUseCase {
    byte[] getWorkflowImage(String itemId, String tenantId, String collectionName);

    LocalizationsDescriptor getAllTranslations(String tenantId);

    List<OthersToDoChartDTO> getOthersToDoChart(String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException;

    List<OthersToDoChartDTO> getMyActionToDoChart(String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException;
}
