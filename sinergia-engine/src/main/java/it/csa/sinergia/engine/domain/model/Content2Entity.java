package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Content2Entity {

    private ObjectId id;
    private ObjectId contentId;
    private ObjectId referenceId;
    private ArrayList<ObjectId> childrenIds;
}
