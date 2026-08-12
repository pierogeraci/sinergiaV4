package it.hndigee.zoon.user.manager.utils;

import it.hndigee.zoon.zoon_utils.utils.Multilingual;

public interface ConstantsMultilingual {
    Multilingual NOT_ADMIN_EXCEPTION = new Multilingual(
            "Permessi amministrazione mancanti",
            "Missing administration permissions");
}
