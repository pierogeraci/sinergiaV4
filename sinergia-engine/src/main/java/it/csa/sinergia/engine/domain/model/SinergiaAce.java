package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaAce {

    private ObjectId id;
    private SinergiaPrincipalType principalType;
    private SinergiaPolicySourceType principalSourceType;
    private Reference principal;
    private List<SinergiaJob> jobs;
}

