package it.hndigee.zoon.zoon_utils.utils;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResultResponse {

    private Object message;
    private Object data;

    public ResultResponse(Object message) {
        this.message = message;
    }
}
