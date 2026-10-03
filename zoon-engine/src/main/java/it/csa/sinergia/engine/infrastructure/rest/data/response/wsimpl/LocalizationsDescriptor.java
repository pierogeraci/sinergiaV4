/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocalizationsDescriptor {

    public static final String TYPE = "translations";
    private String type = TYPE;
    private Map<String, LocalizedMessage> entriesMap = new HashMap<>();

    public void putEntry(LocalizedMessage entry) {
        this.entriesMap.put(entry.getKey(), entry);
    }

}
