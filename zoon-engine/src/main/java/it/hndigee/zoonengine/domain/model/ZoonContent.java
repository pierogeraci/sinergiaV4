package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonContent {

    private ObjectId id;
    private Reference content;
    private Reference entity;
    private Multilingual label;
    private Multilingual placeholder;
    private Boolean multiple;
    private String creationUser;
    private String modificationUser;
    private Date creationDate;
    private Date modificationDate;
}
