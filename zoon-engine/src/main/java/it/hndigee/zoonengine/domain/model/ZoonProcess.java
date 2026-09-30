package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonProcess {
    private String container;
    private ObjectId id;
    private String jbpmId;
    private List<ZoonNode> nodes;
}
