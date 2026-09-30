package it.hndigee.zoonengine.infrastructure.codengine;

import it.hndigee.zoonengine.application.inputport.ItemSaveUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonSDKUseCase;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.service.ZoonSDKImpl;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.TENANT_ID;
import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.ZOON_SDK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class JaninoCodeEngineTest {

    @Test
    void interactive_test_blocks_sdk_writes_without_calling_real_services() {
        ZoonSDKUseCase zoonSDKUseCase = mock(ZoonSDKUseCase.class);
        ItemSaveUseCase itemSaveUseCase = mock(ItemSaveUseCase.class);
        JaninoCodeEngine engine = new JaninoCodeEngine(new ZoonSDKImpl(zoonSDKUseCase, itemSaveUseCase));

        String code = """
                import it.hndigee.zoonengine.application.outputport.ZoonSDK;
                import it.hndigee.zoonengine.domain.model.Item;
                import java.util.Map;

                public class WriteRule {
                    public Object run(Map parameters) {
                        ZoonSDK sdk = (ZoonSDK) parameters.get("zoonSDK");
                        return sdk.save((Item) null, parameters);
                    }
                }
                """;

        assertThatThrownBy(() -> engine.executeRuleForTest("WriteRule", code, new LinkedHashMap<>()))
                .hasCauseInstanceOf(IllegalStateException.class)
                .cause()
                .hasMessage("Janino rule test is read-only: operation 'save' was blocked; no data was changed.");

        verifyNoInteractions(zoonSDKUseCase, itemSaveUseCase);
    }

    @Test
    void interactive_test_keeps_read_operations_available() throws Exception {
        ZoonSDKUseCase zoonSDKUseCase = mock(ZoonSDKUseCase.class);
        ItemSaveUseCase itemSaveUseCase = mock(ItemSaveUseCase.class);
        Item expected = new Item();
        when(zoonSDKUseCase.getItemById(any(), eq("items"), eq("tenant")))
                .thenReturn(expected);

        JaninoCodeEngine engine = new JaninoCodeEngine(new ZoonSDKImpl(zoonSDKUseCase, itemSaveUseCase));
        String code = """
                import it.hndigee.zoonengine.application.outputport.ZoonSDK;
                import it.hndigee.zoonengine.domain.model.Item;
                import it.hndigee.zoonengine.domain.service.ZoonSDKImpl;
                import java.util.Map;

                public class ReadRule {
                    public Object run(Map parameters) {
                        ZoonSDKImpl sdk = (ZoonSDKImpl) parameters.get("zoonSDK");
                        return sdk.getItemById("507f1f77bcf86cd799439011", "items", parameters);
                    }
                }
                """;
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put(TENANT_ID, "tenant");

        assertThat(engine.executeRuleForTest("ReadRule", code, parameters)).isSameAs(expected);
        verify(zoonSDKUseCase).getItemById(any(), eq("items"), eq("tenant"));
        verifyNoInteractions(itemSaveUseCase);
    }

    @Test
    void interactive_test_keeps_nested_rules_read_only() throws Exception {
        ZoonSDKUseCase zoonSDKUseCase = mock(ZoonSDKUseCase.class);
        ItemSaveUseCase itemSaveUseCase = mock(ItemSaveUseCase.class);
        doAnswer(invocation -> {
            Map<String, Object> nestedParameters = invocation.getArgument(1);
            ((it.hndigee.zoonengine.application.outputport.ZoonSDK) nestedParameters.get(ZOON_SDK))
                    .save(null, nestedParameters);
            return null;
        }).when(zoonSDKUseCase).executeRule(eq("NestedRule"), anyMap());

        JaninoCodeEngine engine = new JaninoCodeEngine(new ZoonSDKImpl(zoonSDKUseCase, itemSaveUseCase));
        String code = """
                import it.hndigee.zoonengine.application.outputport.ZoonSDK;
                import java.util.Map;

                public class OuterRule {
                    public Object run(Map parameters) throws Exception {
                        ZoonSDK sdk = (ZoonSDK) parameters.get("zoonSDK");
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
        ZoonSDKUseCase zoonSDKUseCase = mock(ZoonSDKUseCase.class);
        ItemSaveUseCase itemSaveUseCase = mock(ItemSaveUseCase.class);
        Item item = new Item();
        Item saved = new Item();
        when(zoonSDKUseCase.createItem(same(item), anyMap())).thenReturn(saved);

        JaninoCodeEngine engine = new JaninoCodeEngine(new ZoonSDKImpl(zoonSDKUseCase, itemSaveUseCase));
        String code = """
                import it.hndigee.zoonengine.application.outputport.ZoonSDK;
                import it.hndigee.zoonengine.domain.model.Item;
                import java.util.Map;

                public class OperationalRule {
                    public Object run(Map parameters) {
                        ZoonSDK sdk = (ZoonSDK) parameters.get("zoonSDK");
                        return sdk.save((Item) parameters.get("item"), parameters);
                    }
                }
                """;
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("item", item);

        assertThat(engine.executeRule("OperationalRule", code, parameters)).isSameAs(saved);
        verify(zoonSDKUseCase).createItem(same(item), same(parameters));
        verifyNoInteractions(itemSaveUseCase);
    }
}