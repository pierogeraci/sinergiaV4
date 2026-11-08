package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class SearchAssetFieldsTest {
    @Test
    void searchesStandaloneAndEveryEmbeddedFileMetadataField() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setContents(new ArrayList<>(Arrays.asList(content("AssetDocument", false),
                content("secondaryFiles", null), content("children", true))));
        assertThat(SearchAssetFields.forEntity(entity))
                .hasSize(12)
                .contains("data.resources.originalFilename",
                        "data.sinergiaFileAsset.AssetDocument.assetList.resources.originalFilename",
                        "data.sinergiaFileAsset.AssetDocument.assetList.resources.fileExtension",
                        "data.sinergiaFileAsset.AssetDocument.assetList.resources.description",
                        "data.sinergiaFileAsset.AssetDocument.assetList.resources.externalLink",
                        "data.sinergiaFileAsset.secondaryFiles.assetList.resources.originalFilename")
                .noneMatch(path -> path.contains("children"));
    }

    @Test
    void handlesMissingDefinitionsAndRejectsNonLiteralContentPaths() {
        assertThat(SearchAssetFields.forEntity(null)).hasSize(4);
        SinergiaEntity entity = new SinergiaEntity();
        entity.setContents(new ArrayList<>(Arrays.asList(null, new SinergiaContent(),
                content(null, false), content("", false), content("a.b", false),
                content("$field", false))));
        assertThat(SearchAssetFields.forEntity(entity)).isEqualTo(SearchAssetFields.forEntity(null));
    }

    private SinergiaContent content(String name, Boolean byReference) {
        Reference ref = new Reference();
        ref.setName(name);
        SinergiaContent content = new SinergiaContent();
        content.setContent(ref);
        content.setByReference(byReference);
        return content;
    }
}
