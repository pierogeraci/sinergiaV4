package it.csa.sinergia.user.manager.utils;

import it.csa.sinergia.utils.utils.Multilingual;

public interface ConstantsMultilingual {
    Multilingual NOT_ADMIN_EXCEPTION = new Multilingual(
            "Permessi amministrazione mancanti",
            "Missing administration permissions");
}
