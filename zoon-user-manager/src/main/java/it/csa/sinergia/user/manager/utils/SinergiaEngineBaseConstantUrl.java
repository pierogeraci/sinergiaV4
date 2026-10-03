package it.csa.sinergia.user.manager.utils;

import it.csa.sinergia.utils.utils.BaseConstantsUrl;


public class SinergiaEngineBaseConstantUrl extends BaseConstantsUrl {

    public SinergiaEngineBaseConstantUrl(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return SinergiaEngineBaseUrlHolder.getSinergiaEngineBaseUrl();
        }
}
