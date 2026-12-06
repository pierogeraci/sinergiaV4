package it.csa.sinergia.engine.infrastructure.codengine;

import it.csa.sinergia.engine.application.inputport.ItemSaveUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.service.SinergiaSDKImpl;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.TENANT_ID;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.SINERGIA_SDK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class JaninoCodeEngineTest {

    @Test
    void interactive_test_blocks_sdk_writes_without_calling_real_services() {
        SinergiaSDKUseCase sinergiaSDKUseCase = mock(SinergiaSDKUseCase.class);
        ItemSaveUseCase itemSaveUseCase = mock(ItemSaveUseCase.class);
        JaninoCodeEngine engine = new JaninoCodeEngine(new SinergiaSDKImpl(sinergiaSDKUseCase, itemSaveUseCase, mock(it.csa.sinergia.engine.application.inputport.FileUseCase.class), mock(it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase.class), mock(it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemUseCase.class)));

        String code = """
                import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
                import it.csa.sinergia.engine.domain.model.Item;
                import java.util.Map;

                public class WriteRule {
                    public Object run(Map parameters) {
                        SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
                        return sdk.save((Item) null, parameters);
                    }
                }
                """;

        assertThatThrownBy(() -> engine.executeRuleForTest("WriteRule", code, new LinkedHashMap<>()))
                .hasCauseInstanceOf(IllegalStateException.class)
                .cause()
                .hasMessage("Janino rule test is read-only: operation 'save' was blocked; no data was changed.");

        verifyNoInteractions(sinergiaSDKUseCase, itemSaveUseCase);
    }

    @Test
    void interactive_test_keeps_read_operations_available() throws Exception {
        SinergiaSDKUseCase sinergiaSDKUseCase = mock(SinergiaSDKUseCase.class);
        ItemSaveUseCase itemSaveUseCase = mock(ItemSaveUseCase.class);
        Item expected = new Item();
        when(sinergiaSDKUseCase.getItemById(any(), eq("items"), eq("tenant")))
                .thenReturn(expected);

        JaninoCodeEngine engine = new JaninoCodeEngine(new SinergiaSDKImpl(sinergiaSDKUseCase, itemSaveUseCase, mock(it.csa.sinergia.engine.application.inputport.FileUseCase.class), mock(it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase.class), mock(it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemUseCase.class)));
        String code = """
                import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
                import it.csa.sinergia.engine.domain.model.Item;
                import it.csa.sinergia.engine.domain.service.SinergiaSDKImpl;
                import java.util.Map;

                public class ReadRule {
                    public Object run(Map parameters) {
                        SinergiaSDKImpl sdk = (SinergiaSDKImpl) parameters.get("sinergiaSDK");
                        return sdk.getItemById("507f1f77bcf86cd799439011", "items", parameters);
                    }
                }
                """;
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put(TENANT_ID, "tenant");

        assertThat(engine.executeRuleForTest("ReadRule", code, parameters)).isSameAs(expected);
        verify(sinergiaSDKUseCase).getItemById(any(), eq("items"), eq("tenant"));
        verifyNoInteractions(itemSaveUseCase);
    }

    @Test
    void interactive_test_keeps_nested_rules_read_only() throws Exception {
        SinergiaSDKUseCase sinergiaSDKUseCase = mock(SinergiaSDKUseCase.class);
        ItemSaveUseCase itemSaveUseCase = mock(ItemSaveUseCase.class);
        doAnswer(invocation -> {
            Map<String, Object> nestedParameters = invocation.getArgument(1);
            ((it.csa.sinergia.engine.application.outputport.SinergiaSDK) nestedParameters.get(SINERGIA_SDK))
                    .save(null, nestedParameters);
            return null;
        }).when(sinergiaSDKUseCase).executeRule(eq("NestedRule"), anyMap());

        JaninoCodeEngine engine = new JaninoCodeEngine(new SinergiaSDKImpl(sinergiaSDKUseCase, itemSaveUseCase, mock(it.csa.sinergia.engine.application.inputport.FileUseCase.class), mock(it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase.class), mock(it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemUseCase.class)));
        String code = """
                import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
                import java.util.Map;

                public class OuterRule {
                    public Object run(Map parameters) throws Exception {
                        SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
                        return sdk.executeRule("NestedRule", parameters);
                    }
                }
                """;

        assertThatThrownBy(() -> engine.executeRuleForTest("OuterRule", code, new LinkedHashMap<>()))
                .hasCauseInstanceOf(IllegalStateException.class)
                .cause()
                .hasMessage("Janino rule test is read-only: operation 'save' was blocked; no data was changed.");

        verifyNoInteractions(itemSaveUseCase);
    }

    @Test
    void operational_execution_still_uses_the_real_sdk() throws Exception {
        SinergiaSDKUseCase sinergiaSDKUseCase = mock(SinergiaSDKUseCase.class);
        ItemSaveUseCase itemSaveUseCase = mock(ItemSaveUseCase.class);
        Item item = new Item();
        Item saved = new Item();
        when(sinergiaSDKUseCase.createItem(same(item), anyMap())).thenReturn(saved);

        JaninoCodeEngine engine = new JaninoCodeEngine(new SinergiaSDKImpl(sinergiaSDKUseCase, itemSaveUseCase, mock(it.csa.sinergia.engine.application.inputport.FileUseCase.class), mock(it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase.class), mock(it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemUseCase.class)));
        String code = """
                import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
                import it.csa.sinergia.engine.domain.model.Item;
                import java.util.Map;

                public class OperationalRule {
                    public Object run(Map parameters) {
                        SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
                        return sdk.save((Item) parameters.get("item"), parameters);
                    }
                }
                """;
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("item", item);

        assertThat(engine.executeRule("OperationalRule", code, parameters)).isSameAs(saved);
        verify(sinergiaSDKUseCase).createItem(same(item), same(parameters));
        verifyNoInteractions(itemSaveUseCase);
    }
}