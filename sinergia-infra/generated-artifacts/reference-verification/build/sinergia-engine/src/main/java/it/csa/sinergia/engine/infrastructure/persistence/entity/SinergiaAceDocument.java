package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class SinergiaAceDocument extends BaseSinergiaDocument {

    private String principalType;
    private String principalSourceType;
    private ObjectId principalValueId;
    private String principalValueName;
    private List<SinergiaJobDocument> jobs;
}
