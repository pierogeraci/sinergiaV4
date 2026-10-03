package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Component2Layout;
import org.bson.types.ObjectId;

import java.util.List;

public interface Component2LayoutUseCase {

    Component2Layout save(Component2Layout component2Layout, String tenantId, String currentUser);

    Component2Layout findById(ObjectId id, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Component2Layout findByComponentId(ObjectId id, String tenantId);

    Component2Layout addLayoutToComponent(ObjectId id, ObjectId layoutId, String tenantId, String currentUser);

    Component2Layout removeLayoutFromComponent(ObjectId id, ObjectId layoutId, String tenantId, String currentUser);

    List<Component2Layout> findByChildId(ObjectId id, String tenantId);

    List<Component2Layout> findAll(String tenantId);
}
