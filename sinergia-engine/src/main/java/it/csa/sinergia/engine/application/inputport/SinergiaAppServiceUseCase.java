package it.csa.sinergia.engine.application.inputport;

import org.springframework.http.ResponseEntity;

public interface SinergiaAppServiceUseCase {
    ResponseEntity<Object> getRoles();

    ResponseEntity<Object> getEntities();

    ResponseEntity<Object> getAppById(String id);

    ResponseEntity<Object> createApp(Object object);

    ResponseEntity<Object> updateApp(Object object, String id);

    ResponseEntity<Void> deleteApp(String id);

    ResponseEntity<Object> getAllAppsPaged(String limit, String offset, String orderBy, String type, String search);
}
