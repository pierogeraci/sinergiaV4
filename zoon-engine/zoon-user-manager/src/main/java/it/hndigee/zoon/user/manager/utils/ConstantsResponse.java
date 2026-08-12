package it.hndigee.zoon.user.manager.utils;

import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.Data;

@Data
public class ConstantsResponse {

    public static final CustomResponse NOT_ADMIN_EXCEPTION = new CustomResponse(401001, ConstantsMultilingual.NOT_ADMIN_EXCEPTION);


    @Data
    public static class CustomResponse {
        private int code;
        private Multilingual messageMultilingual;

        public CustomResponse(int code, Multilingual messageMultilingual) {
            this.code = code;
            this.messageMultilingual = messageMultilingual;
        }
    }
}
