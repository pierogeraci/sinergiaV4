/*
 * COPYRIGHT (C) 2006-2016 HNDigee S.r.l. All rights reserved.
 */
package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItemPermissionsDTO {

    private List<String> visible = new ArrayList<>();
    private List<String> writable = new ArrayList<>();
    private List<String> addable = new ArrayList<>();
    private List<String> removable = new ArrayList<>();

    public void addVisible(String visible) {
        this.visible.add(visible);
    }

    public void addWritable(String writable) {
        this.writable.add(writable);
    }

    public void addAddable(String addable) {
        this.addable.add(addable);
    }

    public void addRemovable(String removable) {
        this.removable.add(removable);
    }
}
