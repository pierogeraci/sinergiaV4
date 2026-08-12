package it.hndigee.zoon.user.manager.utils;

public class ZoonEngineConstantsUrl {

    public static class ZoonEngineEndpoint extends ZoonEngineBaseConstantUrl {

        private ZoonEngineEndpoint(String value) {
            super(value);
        }

        public final static ZoonEngineEndpoint GET_AUTH_INFO = new ZoonEngineEndpoint("/auth/info");

    }
}
