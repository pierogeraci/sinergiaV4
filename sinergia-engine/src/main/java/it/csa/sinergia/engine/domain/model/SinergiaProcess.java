package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaProcess {
    private String container;
    private ObjectId id;
    private String jbpmId;
    private List<SinergiaNode> nodes;
}
