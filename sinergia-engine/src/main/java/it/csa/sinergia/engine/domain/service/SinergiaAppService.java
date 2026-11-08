package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaAppServiceUseCase;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

@RequiredArgsConstructor
public class SinergiaAppService implements SinergiaAppServiceUseCase {

    @Value("microservice.core")
    private String hostCore;
    private final RestTemplateService restTemplateService;

    private final String ID = "id";
    private final String LIMIT = "limit";
    private final String OFFSET = "offset";
    private final String ORDER_BY = "orderBy";
    private final String TYPE = "type";
    private final String SEARCH = "search";

    @Override
    public ResponseEntity<Object> getRoles() {
        return restTemplateService.get(hostCore + "admin/roles/", Object.class, new HashMap<>());
    }

    @Override
    public ResponseEntity<Object> getEntities() {
        return restTemplateService.get(hostCore + "jcr/entities/", Object.class, new HashMap<>());
    }

    @Override
    public ResponseEntity<Object> getAppById(String id) {
        return restTemplateService.get(hostCore + "app/admin/", Object.class, getHeaderId(id));
    }

    @Override
    public ResponseEntity<Object> createApp(Object object) {
        return restTemplateService.post(hostCore + "app/admin/", new HashMap<>(), object, Object.class);
    }

    @Override
    public ResponseEntity<Object> updateApp(Object object, String id) {
        return restTemplateService.put(hostCore + "app/admin/", getHeaderId(id), object, Object.class);
    }

    @Override
    public ResponseEntity<Void> deleteApp(String id) {
        return restTemplateService.delete(hostCore + "app/admin/", getHeaderId(id));
    }

    @Override
    public ResponseEntity<Object> getAllAppsPaged(String limit, String offset, String orderBy, String type, String search) {
        Map<String, String> header = new HashMap<>();
        header.put(LIMIT, limit);
        header.put(ORDER_BY, orderBy);
        header.put(TYPE, type);
        header.put(SEARCH, search);
        header.put(OFFSET, offset);
        return restTemplateService.get(hostCore + "app/admin/search/paged/", Object.class, header);
    }


    private Map<String, String> getHeaderId(String id) {
        Map<String, String> header = new HashMap<>();
        header.put(ID, id);
        return header;
    }
}
