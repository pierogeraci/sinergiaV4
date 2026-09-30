package it.hndigee.zoon.zoon_utils.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UserAuthDTO {

    private String username;
    private String password;
    /** Codice lingua: "it", "en", ecc. (es. Multilingual.IT) */
    private String language;
    private String tenant;
}
