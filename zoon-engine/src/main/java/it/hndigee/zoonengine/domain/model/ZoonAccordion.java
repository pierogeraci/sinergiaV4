package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonAccordion {

    private ObjectId id;
    private String name;
    private Multilingual label;
    private int row;
    private ArrayList<ZoonAccordionComponent> mobile;
    private ArrayList<ZoonAccordionComponent> tablet;
    private ArrayList<ZoonAccordionComponent> laptop;
    private ArrayList<ZoonAccordionComponent> desktop;
}
