package it.hndigee.zoonengine.infrastructure.model;

import it.hndigee.zoonengine.infrastructure.persistence.entity.TaskDocument;
import lombok.Data;
import org.bson.types.ObjectId;

import java.util.List;

@Data
public class TestDocument extends TaskDocument {
    private List<ObjectId> idList;
    private ObjectId customId;
    private List<TestDocument> childDocs;
    private List<ObjectId> flatList;
}
