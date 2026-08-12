/*
 * COPYRIGHT (C) 2006-2016 HNDigee S.r.l. All rights reserved.
 */
package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItemActionDTO {

    private String name;
    private Multilingual labelMultilingual;
    private String color;
    private String icon;
    private String disabledIf;
    private String hiddenIf;
    private String postAction;
    private String preAction;
    private String actionType;
    private boolean system;
    private List<String> required = new ArrayList<>();

}
