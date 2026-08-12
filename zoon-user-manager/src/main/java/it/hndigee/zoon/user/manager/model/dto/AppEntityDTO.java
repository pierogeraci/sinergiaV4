package it.hndigee.zoon.user.manager.model.dto;


import lombok.Data;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Data
public class AppEntityDTO {

    private Object key;

    private Boolean owner;

    private Object labelMultilingual;

}
