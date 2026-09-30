package it.hndigee.zoon.user.manager.utils;

import it.hndigee.zoon.zoon_utils.utils.BaseConstantsUrl;


public class ZoonEngineBaseConstantUrl extends BaseConstantsUrl {

    public ZoonEngineBaseConstantUrl(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return ZoonEngineBaseUrlHolder.getZoonEngineBaseUrl();
        }
}
