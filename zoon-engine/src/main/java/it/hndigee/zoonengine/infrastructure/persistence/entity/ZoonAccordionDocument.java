package it.hndigee.zoonengine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class ZoonAccordionDocument extends BaseZoonDocument {

    private String name;
    private String labelIT;
    private String labelEN;
    private int row;
    private ArrayList<ZoonAccordionComponentDocument> mobile;
    private ArrayList<ZoonAccordionComponentDocument> tablet;
    private ArrayList<ZoonAccordionComponentDocument> laptop;
    private ArrayList<ZoonAccordionComponentDocument> desktop;
}
