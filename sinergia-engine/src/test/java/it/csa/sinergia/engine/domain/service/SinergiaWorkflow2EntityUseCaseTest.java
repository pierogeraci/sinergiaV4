package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Workflow2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Workflow2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Workflow2EntityDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaWorkflow2EntityUseCaseTest extends TestContainersManagerLight {
    
    private static final String COLLECTION_NAME = "Workflow2Entity";
    private static final String TENANT_ID = "tenantId";
    private static final String CURRENT_USER = "currentUser";
    
    @Autowired
    private MongoDbOutputPort<Workflow2EntityDocument> mongoDbOutputPort;
    @Autowired
    private Workflow2EntityUseCase workflow2EntityUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Workflow2EntityDocument workflow2EntityDocument = new Workflow2EntityDocument();
        workflow2EntityDocument.setWorkflowId(testId(0));
        workflow2EntityDocument.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(workflow2EntityDocument, "tenantId", COLLECTION_NAME);

        workflow2EntityDocument = new Workflow2EntityDocument();
        workflow2EntityDocument.setWorkflowId(testId(1));
        workflow2EntityDocument.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(workflow2EntityDocument, "tenantId", COLLECTION_NAME);

        workflow2EntityDocument = new Workflow2EntityDocument();
        workflow2EntityDocument.setWorkflowId(testId(2));
        workflow2EntityDocument.setChildrenIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(workflow2EntityDocument, "tenantId", COLLECTION_NAME);

    }

    @AfterEach
    void cleanup() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }
    
    @Test
    @DisplayName("Create - Should create a new Workflow2Entity")
    void create_ShouldCreateANewRelation() {
        Workflow2Entity newWorkflow2Entity = new Workflow2Entity();
        newWorkflow2Entity.setWorkflowId(testId(3));
        newWorkflow2Entity.setChildrenIds(List.of(testId(6), testId(7)));

        Workflow2Entity created = workflow2EntityUseCase.create(newWorkflow2Entity, TENANT_ID, CURRENT_USER);
        
        assertThat(created).isNotNull();
        assertThat(created.getWorkflowId()).isEqualTo(newWorkflow2Entity.getWorkflowId());
        assertThat(created.getChildrenIds()).containsExactlyInAnyOrderElementsOf(newWorkflow2Entity.getChildrenIds());
    }
    
    @Test
    @DisplayName("Create - Null Workflow2Entity - Should throw IllegalArgumentException")
    void create_NullWorkflow2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.create(null, TENANT_ID, CURRENT_USER)
        );
    }
    
    @Test
    @DisplayName("Create - Null ChildrenIds - Should initialize to empty list")
    void create_NullChildrenIds_ShouldInitializeToEmptyList() {
        Workflow2Entity newWorkflow2Entity = new Workflow2Entity();
        newWorkflow2Entity.setWorkflowId(testId(4));
        newWorkflow2Entity.setChildrenIds(null);

        Workflow2Entity created = workflow2EntityUseCase.create(newWorkflow2Entity, TENANT_ID, CURRENT_USER);
        
        assertThat(created).isNotNull();
        assertThat(created.getWorkflowId()).isEqualTo(newWorkflow2Entity.getWorkflowId());
        assertThat(created.getChildrenIds()).isEmpty();
    }
    
    @Test
    @DisplayName("Create - Null Db Name - Should throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        Workflow2Entity newWorkflow2Entity = new Workflow2Entity();
        newWorkflow2Entity.setWorkflowId(testId(5));
        newWorkflow2Entity.setChildrenIds(List.of(testId(8), testId(9)));

        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.create(newWorkflow2Entity, null, CURRENT_USER)
        );
    }
    
    @Test
    @DisplayName("Create - Blank Db Name - Should throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        Workflow2Entity newWorkflow2Entity = new Workflow2Entity();
        newWorkflow2Entity.setWorkflowId(testId(6));
        newWorkflow2Entity.setChildrenIds(List.of(testId(10), testId(11)));

        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.create(newWorkflow2Entity, "", CURRENT_USER)
        );
    }
    
    @Test
    @DisplayName("Update - Should update an existing Workflow2Entity")
    void update_ShouldUpdateExistingRelation() {
        ObjectId workflowId = testId(0);
        Workflow2Entity existingWorkflow2Entity = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);
        existingWorkflow2Entity.setWorkflowId(testId(99));

        Workflow2Entity updated = workflow2EntityUseCase.update(existingWorkflow2Entity, TENANT_ID, CURRENT_USER);
        
        assertThat(updated).isNotNull();
        assertThat(updated.getWorkflowId()).isEqualTo(testId(99));
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrderElementsOf(existingWorkflow2Entity.getChildrenIds());
        assertThat(updated.getId()).isEqualTo(existingWorkflow2Entity.getId());
        
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, 
                () -> workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID)
        );
    }
    
    @Test
    @DisplayName("Update - Null Workflow2Entity - Should throw IllegalArgumentException")
    void update_NullWorkflow2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }
    
    @Test
    @DisplayName("Update - Null Workflow2Entity Id - Should throw IllegalArgumentException")
    void update_NullWorkflow2EntityId_ShouldThrowIllegalArgumentException() {
        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setWorkflowId(testId(7));
        workflow2Entity.setChildrenIds(List.of(testId(12), testId(13)));
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.update(workflow2Entity, TENANT_ID, CURRENT_USER)
        );
    }
    
    @Test
    @DisplayName("Update - Not Existing Workflow2Entity - Should throw ResourceNotFoundBusinessException")
    void update_NotExistingWorkflow2Entity_ShouldThrowResourceNotFoundBusinessException() {
        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(testId(999)); // Non-existing Id
        workflow2Entity.setWorkflowId(testId(8));
        workflow2Entity.setChildrenIds(List.of(testId(14), testId(15)));
        
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> 
            workflow2EntityUseCase.update(workflow2Entity, TENANT_ID, CURRENT_USER)
        );
    }
    
    @Test
    @DisplayName("Update - Null Db Name - Should throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(testId(1));
        workflow2Entity.setWorkflowId(testId(9));
        workflow2Entity.setChildrenIds(List.of(testId(16), testId(17)));

        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.update(workflow2Entity, null, CURRENT_USER)
        );
    }
    
    @Test
    @DisplayName("Update - Blank Db Name - Should throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(testId(1));
        workflow2Entity.setWorkflowId(testId(10));
        workflow2Entity.setChildrenIds(List.of(testId(18), testId(19)));

        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.update(workflow2Entity, "", CURRENT_USER)
        );
    }
    
    @Test
    @DisplayName("Find by Id - Should return existing Workflow2Entity")
    void findById_ShouldReturnExistingWorkflow2Entity() {
        ObjectId workflowId = testId(1);
        Workflow2Entity foundWorkflow2Entity = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);
        
        ObjectId relationId = foundWorkflow2Entity.getId();
        
        Workflow2Entity workflow2Entity = workflow2EntityUseCase.findById(relationId, TENANT_ID);
        
        assertThat(workflow2Entity).isNotNull();
        assertThat(workflow2Entity.getWorkflowId()).isEqualTo(workflowId);
        assertThat(workflow2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }
    
    @Test
    @DisplayName("Find by Id - Null Id - Should throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.findById(null, TENANT_ID)
        );
    }
    
    @Test
    @DisplayName("Find by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                workflow2EntityUseCase.findById(nonExistingId, TENANT_ID)
        );
    }
    
    @Test
    @DisplayName("Find by Id - Null Db Name - Should throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(2);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.findById(workflowId, null)
        );
    }
    
    @Test
    @DisplayName("Find by Id - Blank Db Name - Should throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(2);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            workflow2EntityUseCase.findById(workflowId, "")
        );
    }

    @Test
    @DisplayName("Find by Workflow Id - Should return existing Workflow2Entity")
    void findByWorkflowId_ShouldReturnExistingWorkflow2Entity() {
        ObjectId workflowId = testId(1);
        Workflow2Entity foundWorkflow2Entity = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);

        assertThat(foundWorkflow2Entity).isNotNull();
        assertThat(foundWorkflow2Entity.getWorkflowId()).isEqualTo(workflowId);
        assertThat(foundWorkflow2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Workflow Id - Null Id - Should throw IllegalArgumentException")
    void findByWorkflowId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.findByWorkflowId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Workflow Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findByWorkflowId_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                workflow2EntityUseCase.findByWorkflowId(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Workflow Id - Null Db Name - Should throw IllegalArgumentException")
    void findByWorkflowId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.findByWorkflowId(workflowId, null)
        );
    }

    @Test
    @DisplayName("Find by Workflow Id - Blank Db Name - Should throw IllegalArgumentException")
    void findByWorkflowId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.findByWorkflowId(workflowId, "")
        );
    }

    @Test
    @DisplayName("Delete by Id - Should delete existing Workflow2Entity")
    void deleteById_ShouldDeleteExistingWorkflow2Entity() {
        ObjectId workflowId = testId(1);
        Workflow2Entity existingWorkflow2Entity = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);

        workflow2EntityUseCase.deleteById(existingWorkflow2Entity.getId(), TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                workflow2EntityUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(2);
        Workflow2Entity existingWorkflow2Entity = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);

        ObjectId relationId = existingWorkflow2Entity.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.deleteById(relationId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(2);
        Workflow2Entity existingWorkflow2Entity = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);

        ObjectId relationId = existingWorkflow2Entity.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.deleteById(relationId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Workflow - Should add child to existing Workflow2Entity")
    void addChildToWorkflow_ShouldAddChildToExistingWorkflow2Entity() {
        ObjectId workflowId = testId(0);
        ObjectId childId = testId(3);

        Workflow2Entity relation = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);

        Workflow2Entity updatedWorkflow = workflow2EntityUseCase.addChildToWorkflow(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedWorkflow).isNotNull();
        assertThat(updatedWorkflow.getWorkflowId()).isEqualTo(workflowId);
        assertThat(updatedWorkflow.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), childId);
    }

    @Test
    @DisplayName("Add Child to Workflow - Null Id - Should throw IllegalArgumentException")
    void addChildToWorkflow_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.addChildToWorkflow(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Workflow - Null Child Id - Should throw IllegalArgumentException")
    void addChildToWorkflow_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.addChildToWorkflow(workflowId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Workflow - Not Existing Workflow - Should throw ResourceNotFoundBusinessException")
    void addChildToWorkflow_NotExistingWorkflow_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingWorkflowId = testId(999);
        ObjectId childId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                workflow2EntityUseCase.addChildToWorkflow(nonExistingWorkflowId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Workflow - Null Db Name - Should throw IllegalArgumentException")
    void addChildToWorkflow_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.addChildToWorkflow(workflowId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Workflow - Blank Db Name - Should throw IllegalArgumentException")
    void addChildToWorkflow_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.addChildToWorkflow(workflowId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Workflow - Should remove child from existing Workflow2Entity")
    void removeChildFromWorkflow_ShouldRemoveChildFromExistingWorkflow2Entity() {
        ObjectId workflowId = testId(1);
        ObjectId childId = testId(2);

        Workflow2Entity relation = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);

        Workflow2Entity updatedWorkflow = workflow2EntityUseCase.removeChildFromWorkflow(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedWorkflow).isNotNull();
        assertThat(updatedWorkflow.getWorkflowId()).isEqualTo(workflowId);
        assertThat(updatedWorkflow.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Child from Workflow - Null Id - Should throw IllegalArgumentException")
    void removeChildFromWorkflow_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.removeChildFromWorkflow(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Workflow - Null Child Id - Should throw IllegalArgumentException")
    void removeChildFromWorkflow_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.removeChildFromWorkflow(workflowId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Workflow - Not Existing Workflow - Should throw ResourceNotFoundBusinessException")
    void removeChildFromWorkflow_NotExistingWorkflow_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingWorkflowId = testId(999);
        ObjectId childId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                workflow2EntityUseCase.removeChildFromWorkflow(nonExistingWorkflowId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Workflow - Null Db Name - Should throw IllegalArgumentException")
    void removeChildFromWorkflow_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.removeChildFromWorkflow(workflowId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Workflow - Blank Db Name - Should throw IllegalArgumentException")
    void removeChildFromWorkflow_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.removeChildFromWorkflow(workflowId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should return all Workflow2Entity relations")
    void findAll_ShouldReturnAllWorkflow2EntityRelations() {
        List<Workflow2Entity> allRelations = workflow2EntityUseCase.findAll(TENANT_ID);

        assertThat(allRelations).hasSize(3);

        assertThat(allRelations.get(0).getWorkflowId()).isEqualTo(testId(0));
        assertThat(allRelations.get(0).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2));

        assertThat(allRelations.get(1).getWorkflowId()).isEqualTo(testId(1));
        assertThat(allRelations.get(1).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));

        assertThat(allRelations.get(2).getWorkflowId()).isEqualTo(testId(2));
        assertThat(allRelations.get(2).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find All - Empty Collection - Should return empty list")
    void findAll_EmptyCollection_ShouldReturnEmptyList() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);

        List<Workflow2Entity> allRelations = workflow2EntityUseCase.findAll(TENANT_ID);

        assertThat(allRelations).isEmpty();
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflow2EntityUseCase.findAll("")
        );
    }
}
