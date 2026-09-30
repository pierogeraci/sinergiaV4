package it.hndigee.zoon.entity.utils;

import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.Data;

@Data
public class ConstantsResponse {

    public static final CustomResponse PARTIAL_COLLABORATOR_EXCEPTION = new CustomResponse(400002, Multilingual.PARTIAL_COLLABORATOR_EXCEPTION_MESSAGE);
    public static final CustomResponse PARTIAL_MULTI_ACTION_EXCEPTION = new CustomResponse(412001, ConstantsMultilingual.MSG_PARTIAL_MULTI_ACTION);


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
