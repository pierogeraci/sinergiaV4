/*
 * COPYRIGHT (C) 2006-2016 HNDigee S.r.l. All rights reserved.
 */

package it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleBean {

    private String name = null;
    private List<String> entityIdList = new ArrayList<>();
    private Map<String, Object> parameters = new HashMap<>();

}
