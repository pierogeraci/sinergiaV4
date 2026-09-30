package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonAccordionDTO {

    private String id;
    private String name;
    private String labelIT;
    private String labelEN;
    private Integer row;
    private ArrayList<ZoonAccordionComponentDTO> mobile;
    private ArrayList<ZoonAccordionComponentDTO> tablet;
    private ArrayList<ZoonAccordionComponentDTO> laptop;
    private ArrayList<ZoonAccordionComponentDTO> desktop;
}
