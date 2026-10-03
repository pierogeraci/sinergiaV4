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
public class ItemActionDTO {

    private String name;
    private Multilingual labelMultilingual;
    private String color;
    private String icon;
    private String disabledIf;
    private String hiddenIf;
    private String postAction;
    private String preAction;
    /**
     * Testo della richiesta di conferma da mostrare prima di eseguire l'azione.
     * Se valorizzato, il client chiede conferma all'utente e non invia la richiesta
     * finché non la ottiene. Vuoto o assente significa nessuna conferma.
     */
    private String confirmationMessage;
    private String actionType;
    private boolean system;
    private List<String> required = new ArrayList<>();

}
