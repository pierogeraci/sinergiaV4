package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaContentDTO {

    private String id;
    private ReferenceDTO content;
    private ReferenceDTO entity;
    private String labelIT;
    private String labelEN;
    private String placeholderIT;
    private String placeholderEN;
    private Boolean multiple;
    /** Vedi SinergiaContent.byReference. */
    private Boolean byReference;
    /** Vedi SinergiaContent.layoutName. */
    private String layoutName;
    private Date creationDate;
    private String creationUser;
    private Date modificationDate;
    private String modificationUser;
}
