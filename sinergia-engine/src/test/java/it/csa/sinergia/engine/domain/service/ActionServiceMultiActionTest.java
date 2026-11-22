package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ActionServiceMultiActionTest {

    private static final Map<String, Object> CALLER = Map.of("currentProfile", "caller-profile");

    @Test
    void reportsPartialSuccessAndFailureCounts() throws Exception {
        ActionService service = serviceWithItems(List.of("item-1"), true);

        Map<?, ?> result = (Map<?, ?>) service.executeMultiAction(
                "approve", List.of(new ObjectId().toHexString(), new ObjectId().toHexString()),
                "tenant", "documents", CALLER);

        assertThat(result.get("status")).isEqualTo("PARTIAL");
        assertThat(result.get("requestedCount")).isEqualTo(2);
        assertThat(result.get("succeededCount")).isEqualTo(1);
        assertThat(result.get("failedCount")).isEqualTo(1);
        assertThat(result.get("results")).isEqualTo(List.of("item-1"));
        List<?> failures = (List<?>) result.get("failures");
        assertThat(failures).hasSize(1);
        assertThat(((Map<?, ?>) failures.get(0)).get("error")).isEqualTo("simulated item failure");
    }

    @Test
    void authorizesEveryItemAsTheCallerNotAsThePersistedUser() throws Exception {
        ActionService service = serviceWithItems(List.of("item-1", "item-2"), false);
        Item first = lastMappedItems.get(0);
        Item second = lastMappedItems.get(1);

        service.executeMultiAction("approve",
                List.of(new ObjectId().toHexString(), new ObjectId().toHexString()), "tenant", "documents", CALLER);

        verify(first).setCurrentUserInfo(CALLER);
        verify(second).setCurrentUserInfo(CALLER);
    }

    @Test
    void reportsInvalidIdsAsFailuresWithoutQueryingMongo() throws Exception {
        ActionService service = serviceWithItems(List.of(), true);

        Map<?, ?> result = (Map<?, ?>) service.executeMultiAction(
                "approve", java.util.Arrays.asList("not-an-id", null), "tenant", "documents", CALLER);

        assertThat(result.get("status")).isEqualTo("FAILED");
        assertThat(result.get("failedCount")).isEqualTo(2);
        assertThat((List<?>) result.get("failures")).hasSize(2);
    }

    @Test
    void distinguishesCompleteAndFullyFailedRuns() throws Exception {
        ActionService successful = serviceWithItems(List.of("item-1", "item-2"), false);
        Map<?, ?> complete = (Map<?, ?>) successful.executeMultiAction(
                "approve", List.of(new ObjectId().toHexString(), new ObjectId().toHexString()),
                "tenant", "documents", CALLER);

        assertThat(complete.get("status")).isEqualTo("COMPLETED");
        assertThat(complete.get("succeededCount")).isEqualTo(2);
        assertThat(complete.get("failedCount")).isEqualTo(0);

        ActionService failed = serviceWithItems(List.of(), true);
        Map<?, ?> failure = (Map<?, ?>) failed.executeMultiAction(
                "approve", List.of(new ObjectId().toHexString(), new ObjectId().toHexString()),
                "tenant", "documents", CALLER);

        assertThat(failure.get("status")).isEqualTo("FAILED");
        assertThat(failure.get("succeededCount")).isEqualTo(0);
        assertThat(failure.get("failedCount")).isEqualTo(2);
    }

    private List<Item> lastMappedItems;

    @SuppressWarnings("unchecked")
    private ActionService serviceWithItems(List<String> successfulResults, boolean failUnlistedItems) throws Exception {
        MongoDbOutputPort<ItemDocument> mongo = mock(MongoDbOutputPort.class);
        ItemDocumentMapper mapper = mock(ItemDocumentMapper.class);
        ItemDocument document = new ItemDocument();
        when(mongo.findById(any(ObjectId.class), eq("tenant"), eq("documents"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(document));

        Item firstItem = mock(Item.class);
        Item secondItem = mock(Item.class);
        lastMappedItems = List.of(firstItem, secondItem);
        AtomicInteger mappedItemCount = new AtomicInteger();
        when(mapper.outputObj2DomainObj(any(ItemDocument.class))).thenAnswer(invocation ->
                mappedItemCount.getAndIncrement() == 0 ? firstItem : secondItem);

        ActionService service = spy(new ActionService(
                mock(CodeEngineOutPort.class), mongo, mapper, mock(RuleUseCase.class),
                mock(SinergiaActionUseCase.class), mock(SinergiaEntityUseCase.class),
                mock(SinergiaPolicyUseCase.class), mock(ItemSaveUseCase.class),
                mock(ItemDeleteUseCase.class), mock(ItemWorkflowStartService.class)));

        if (successfulResults.size() == 2) {
            doReturn(successfulResults.get(0)).when(service).executeSingleAction("approve", firstItem);
            doReturn(successfulResults.get(1)).when(service).executeSingleAction("approve", secondItem);
        } else if (successfulResults.size() == 1) {
            doReturn(successfulResults.get(0)).when(service).executeSingleAction("approve", firstItem);
            if (failUnlistedItems) {
                doThrow(new IllegalStateException("simulated item failure"))
                        .when(service).executeSingleAction("approve", secondItem);
            }
        } else if (failUnlistedItems) {
            doThrow(new IllegalStateException("simulated item failure"))
                    .when(service).executeSingleAction(eq("approve"), any(Item.class));
        }
        return service;
    }
}
