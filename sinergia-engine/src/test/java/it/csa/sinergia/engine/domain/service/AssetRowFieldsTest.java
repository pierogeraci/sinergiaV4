package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * I campi di una riga asset embedded devono venire dall'entità dell'asset, non dall'item
 * che lo ospita: le due entità hanno in generale proprietà con nomi diversi.
 */
class AssetRowFieldsTest {
    private static final String TENANT = "master";
    private static final String ITEM_ID = new ObjectId().toHexString();

    private final SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
    private final SinergiaSDKUseCase sdk = mock(SinergiaSDKUseCase.class);
    private final AssetService service = new AssetService(null, null, null, sdk, entities, null, null);

    @Test
    void rowExposesTheAssetEntityFieldsEvenWhenTheHostHasNoneOfThem() {
        SinergiaEntity host = entity("titolo");
        SinergiaEntity invoices = entity("description", "documentType-fp", "elementType-fp", "documentType_fp");
        invoices.setSinergiaDoc(true);
        when(entities.findByNameLastVersion("project", TENANT)).thenReturn(host);
        when(entities.findByNameLastVersionAnyStatus("supplierInvoices", TENANT)).thenReturn(invoices);
        when(entities.findByNameLastVersion("supplierInvoices", TENANT)).thenReturn(invoices);

        LinkedHashMap<String, Object> row = new LinkedHashMap<>();
        row.put("jcrUUID", "6ad52b2438fb500a7ec91b99");
        row.put("description", "fattura");
        row.put("documentType-fp", "Principale");
        row.put("elementType-fp", "File");
        row.put("documentType_fp", "Allegato");
        row.put("titolo", "valore dell'ospite");
        stubItem("supplierInvoices", row);

        Map<String, Object> asset = onlyRow();

        assertEquals("fattura", asset.get("description"));
        assertEquals("Principale", asset.get("documentType-fp"));
        assertEquals("File", asset.get("elementType-fp"));
        assertEquals("Allegato", asset.get("documentType_fp"));
        assertFalse(asset.containsKey("titolo"), "le proprietà dell'item ospite non appartengono alla riga");
        assertEquals("supplierInvoices", asset.get("entityJcrName"));
    }

    @Test
    void rowWhoseEntityIsNotAnAssetStaysExcluded() {
        when(entities.findByNameLastVersion("project", TENANT)).thenReturn(entity("description"));
        when(entities.findByNameLastVersionAnyStatus("notice", TENANT)).thenReturn(entity("description"));

        LinkedHashMap<String, Object> row = new LinkedHashMap<>();
        row.put("jcrUUID", "6ad52b2438fb500a7ec91b98");
        row.put("description", "avviso");
        stubItem("notice", row);

        @SuppressWarnings("unchecked")
        List<Object> rows = (List<Object>) service.getAssets(ITEM_ID, "project", TENANT).get("assetList");
        assertTrue(rows.isEmpty());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> onlyRow() {
        List<Map<String, Object>> rows =
                (List<Map<String, Object>>) service.getAssets(ITEM_ID, "project", TENANT).get("assetList");
        assertEquals(1, rows.size());
        return rows.get(0);
    }

    private void stubItem(String bucket, LinkedHashMap<String, Object> row) {
        LinkedHashMap<String, Object> assetEntry = new LinkedHashMap<>();
        assetEntry.put("entityName", bucket);
        assetEntry.put("assetList", new ArrayList<>(List.of(row)));
        LinkedHashMap<String, Object> fileAsset = new LinkedHashMap<>();
        fileAsset.put(bucket, assetEntry);
        ItemDTO dto = new ItemDTO();
        dto.getData().put("itemId", ITEM_ID);
        dto.getData().put("entityName", "project");
        dto.getData().put("sinergiaFileAsset", fileAsset);
        when(sdk.getItemById(any(ObjectId.class), eq("projectInstances"), eq(TENANT))).thenReturn(new Item(dto));
    }

    private SinergiaEntity entity(String... propertyNames) {
        SinergiaEntity entity = new SinergiaEntity();
        ArrayList<SinergiaProperty> properties = new ArrayList<>();
        for (String name : propertyNames) {
            SinergiaProperty property = new SinergiaProperty();
            property.setPropertyName(name);
            properties.add(property);
        }
        entity.setProperties(properties);
        entity.setPermissions(new ArrayList<>());
        return entity;
    }
}
