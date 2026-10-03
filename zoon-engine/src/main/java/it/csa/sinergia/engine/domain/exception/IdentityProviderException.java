package it.csa.sinergia.engine.domain.exception;

public class IdentityProviderException extends BaseSinergiaBusinessException{

    final Exception originalException;


    public IdentityProviderException(String message, String errorCode, Exception e) {

        super(message, errorCode);
        this.originalException = e;
    }
}
