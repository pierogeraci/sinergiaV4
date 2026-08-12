package it.hndigee.zoonengine.domain.exception;

public class IdentityProviderException extends BaseZoonBusinessException{

    final Exception originalException;


    public IdentityProviderException(String message, String errorCode, Exception e) {

        super(message, errorCode);
        this.originalException = e;
    }
}
