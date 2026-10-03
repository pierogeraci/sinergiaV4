package it.csa.sinergia.engine.application.outputport;

import com.mongodb.client.gridfs.model.GridFSFile;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;

import java.util.List;
import java.util.Optional;

public interface MongoDbFileManagementOutputPort<T> {


    ObjectId saveFile(FileModel fileModel, String databaseName);

    Optional<GridFsResource> getFileById(ObjectId id, String databaseName);

    Optional<GridFsResource> getMaxVersionFileByItemId(String itemId, String databaseName);

    List<GridFsResource> getFiles(Query searchQuery, String databaseName);

    SearchResults<GridFSFile> searchFiles(Query searchQuery,
                                          Query countQuery,
                                          Pageable pageable,
                                          String databaseName);

    boolean logicalDeleteFileById(ObjectId id, String databaseName, String profileId);

    boolean restoreDeletedFileById(ObjectId id, String databaseName, String profileId);

    boolean deleteFileById(ObjectId id, String databaseName);

    int deleteAllFilesByItemId(String itemId, String databaseName);

    ObjectId updateFile(ObjectId id, FileModel fileModel, String databaseName);

    ObjectId replaceMetadataFieldValue(ObjectId id, String fieldName, String newFieldValue, String databaseName);
}
