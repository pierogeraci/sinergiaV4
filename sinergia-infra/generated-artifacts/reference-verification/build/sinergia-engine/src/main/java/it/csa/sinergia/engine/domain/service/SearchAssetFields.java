package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;

import java.util.ArrayList;
import java.util.List;

/** Persisted file metadata paths, including assets embedded in the owning item. */
final class SearchAssetFields {
    private static final List<String> METADATA = List.of(
            "originalFilename", "fileExtension", "description", "externalLink");

    private SearchAssetFields() {}

    static List<String> forEntity(SinergiaEntity entity) {
        List<String> paths = new ArrayList<>();
        addResources(paths, "data.resources.");
        if (entity != null && entity.getContents() != null) {
            for (SinergiaContent content : entity.getContents()) {
                if (content == null || Boolean.TRUE.equals(content.getByReference())
                        || content.getContent() == null) continue;
                String name = content.getContent().getName();
                if (name == null || name.isBlank() || name.contains(".") || name.startsWith("$")) continue;
                // Mongo dot notation traverses every element of assetList.
                addResources(paths, "data.sinergiaFileAsset." + name + ".assetList.resources.");
            }
        }
        return paths;
    }

    private static void addResources(List<String> paths, String prefix) {
        METADATA.forEach(field -> paths.add(prefix + field));
    }
}
