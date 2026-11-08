package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaAccordionDTO {

    private String id;
    private String name;
    private String labelIT;
    private String labelEN;
    private Integer row;
    private ArrayList<SinergiaAccordionComponentDTO> mobile;
    private ArrayList<SinergiaAccordionComponentDTO> tablet;
    private ArrayList<SinergiaAccordionComponentDTO> laptop;
    private ArrayList<SinergiaAccordionComponentDTO> desktop;
}
