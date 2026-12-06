package it.csa.sinergia.engine.application.outputport;

import java.util.List;
public interface JbpmnOutputPort {

    void createUser(String username, String tenantId);
    void deleteUser(String username, String tenantId);
    List<String> getAllUsers(String tenantId);
}
