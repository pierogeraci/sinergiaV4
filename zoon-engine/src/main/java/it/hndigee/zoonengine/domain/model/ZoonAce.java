package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonAce {

    private ObjectId id;
    private ZoonPrincipalType principalType;
    private ZoonPolicySourceType principalSourceType;
    private Reference principal;
    private List<ZoonJob> jobs;
}

