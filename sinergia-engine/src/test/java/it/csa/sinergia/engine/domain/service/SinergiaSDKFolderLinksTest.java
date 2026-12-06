package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.FileUseCase;
import it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase;
import it.csa.sinergia.engine.application.inputport.ItemSaveUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyNodeDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_USER_INFO;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.TENANT_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Metodi SDK per i collegamenti a più cartelle: delega con l'identità passata dalla regola. */
class SinergiaSDKFolderLinksTest {

    private static final String ITEM = "6acf62c5ee43796406937615";
    private static final String FOLDER = "6ac88abf980959629e370c5a";

    private ItemHierarchyMoveUseCase hierarchy;
    private ItemUseCase items;
    private SinergiaSDKImpl sdk;
    private Map<String, Object> userInfo;
    private Map<String, Object> parameters;

    @BeforeEach
    void setUp() {
        hierarchy = mock(ItemHierarchyMoveUseCase.class);
        items = mock(ItemUseCase.class);
        sdk = new SinergiaSDKImpl(mock(SinergiaSDKUseCase.class), mock(ItemSaveUseCase.class), mock(FileUseCase.class),
                mock(NoteAndAttachmentUseCase.class), mock(SinergiaEntityUseCase.class), hierarchy, items);
        userInfo = new HashMap<>();
        userInfo.put(CURRENT_PROFILE, "p1");
        parameters = new HashMap<>();
        parameters.put(TENANT_ID, "master");
        parameters.put(CURRENT_USER_INFO, userInfo);
    }

    @Test
    void link_and_unlink_delegate_with_the_rule_profile() {
        Item linked = mock(Item.class);
        when(hierarchy.linkItemToFolder(ITEM, FOLDER, "master", userInfo)).thenReturn(linked);

        assertThat(sdk.linkItemToFolder(ITEM, FOLDER, parameters)).isSameAs(linked);
        sdk.unlinkItemFromFolder(ITEM, FOLDER, parameters);

        verify(hierarchy).unlinkItemFromFolder(ITEM, FOLDER, "master", userInfo);
    }

    @Test
    void identity_is_mandatory() {
        parameters.remove(CURRENT_USER_INFO);
        assertThatThrownBy(() -> sdk.linkItemToFolder(ITEM, FOLDER, parameters)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> sdk.getLinkedFolders(ITEM, parameters)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(hierarchy, items);
    }

    @Test
    void linked_folders_are_returned_as_plain_rows() throws Exception {
        HierarchyNodeDTO node = mock(HierarchyNodeDTO.class);
        when(node.getId()).thenReturn(FOLDER);
        when(node.getEntityName()).thenReturn("Archivio");
        when(node.getTitle()).thenReturn("Cartella A");
        when(node.isSinergiaFolder()).thenReturn(true);
        when(items.getLinkedFolders(ITEM, "master", userInfo)).thenReturn(List.of(node));

        List<Map<String, Object>> rows = sdk.getLinkedFolders(ITEM, parameters);

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("id", FOLDER).containsEntry("entityName", "Archivio")
                .containsEntry("title", "Cartella A").containsEntry("sinergiaFolder", true);
    }

    @Test
    void read_only_copy_rejects_writes_but_allows_the_read() throws Exception {
        SinergiaSDKImpl readOnly = sdk.readOnlyCopy();
        assertThatThrownBy(() -> readOnly.linkItemToFolder(ITEM, FOLDER, parameters)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> readOnly.unlinkItemFromFolder(ITEM, FOLDER, parameters)).isInstanceOf(IllegalStateException.class);
        when(items.getLinkedFolders(ITEM, "master", userInfo)).thenReturn(List.of());
        assertThat(readOnly.getLinkedFolders(ITEM, parameters)).isEmpty();
        verifyNoInteractions(hierarchy);
    }
}
