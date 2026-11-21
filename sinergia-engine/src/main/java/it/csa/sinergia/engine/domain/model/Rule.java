package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Rule {

    private ObjectId id;
    private String name;
    private String description;
    private String code;
    private String language;
    private ZoonRuleUsage usage;
    private Date creationDate;
    private String creationUser;
    private Date modificationDate;
    private String modificationUser;

    public enum ZoonRuleUsage {
        VALIDATION,
        ENTITYACTION,
        ACTION,
        PRINCIPAL,
        VALUES,
        CREATION,
        TITLE,
        /** Servizio REST invocabile da sistemi esterni tramite sinergia-api (POST /v1/api/rules/{nome}). */
        API;
    }

}
