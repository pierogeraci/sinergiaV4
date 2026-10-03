package it.csa.sinergia.engine.infrastructure.persistence.entity;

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
public class SinergiaAccordionDocument extends BaseSinergiaDocument {

    private String name;
    private String labelIT;
    private String labelEN;
    private int row;
    private ArrayList<SinergiaAccordionComponentDocument> mobile;
    private ArrayList<SinergiaAccordionComponentDocument> tablet;
    private ArrayList<SinergiaAccordionComponentDocument> laptop;
    private ArrayList<SinergiaAccordionComponentDocument> desktop;
}
