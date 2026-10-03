package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
@AllArgsConstructor
public class Content2EntityDocument extends BaseSinergiaDocument {

    private ObjectId contentId;
    private ObjectId referenceId;
    private ArrayList<ObjectId> childrenIds;
}
