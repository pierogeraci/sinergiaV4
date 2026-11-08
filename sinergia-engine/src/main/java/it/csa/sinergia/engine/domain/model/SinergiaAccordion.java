package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaAccordion {

    private ObjectId id;
    private String name;
    private Multilingual label;
    private int row;
    private ArrayList<SinergiaAccordionComponent> mobile;
    private ArrayList<SinergiaAccordionComponent> tablet;
    private ArrayList<SinergiaAccordionComponent> laptop;
    private ArrayList<SinergiaAccordionComponent> desktop;
}
