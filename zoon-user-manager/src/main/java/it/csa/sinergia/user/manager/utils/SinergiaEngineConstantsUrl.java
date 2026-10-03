package it.csa.sinergia.user.manager.utils;

public class SinergiaEngineConstantsUrl {

    public static class ZoonEngineEndpoint extends SinergiaEngineBaseConstantUrl {

        private ZoonEngineEndpoint(String value) {
            super(value);
        }

        public final static ZoonEngineEndpoint GET_AUTH_INFO = new ZoonEngineEndpoint("/auth/info");

    }
}
