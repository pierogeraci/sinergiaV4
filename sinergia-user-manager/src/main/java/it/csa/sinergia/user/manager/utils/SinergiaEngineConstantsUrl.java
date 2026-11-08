package it.csa.sinergia.user.manager.utils;

public class SinergiaEngineConstantsUrl {

    public static class SinergiaEngineEndpoint extends SinergiaEngineBaseConstantUrl {

        private SinergiaEngineEndpoint(String value) {
            super(value);
        }

        public final static SinergiaEngineEndpoint GET_AUTH_INFO = new SinergiaEngineEndpoint("/auth/info");

    }
}
