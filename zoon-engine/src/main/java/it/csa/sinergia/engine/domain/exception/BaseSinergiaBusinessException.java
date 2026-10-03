package it.csa.sinergia.engine.domain.exception;

public class BaseSinergiaBusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private String errorCode;

    public BaseSinergiaBusinessException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public BaseSinergiaBusinessException(String message, Throwable cause, String errorCode) {

        super(message, cause);
        this.errorCode = errorCode;
    }

    public BaseSinergiaBusinessException(Throwable cause, String errorCode) {
        super(cause);
        this.errorCode = errorCode;

    }

    public BaseSinergiaBusinessException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace, String errorCode) {
        super(message, cause, enableSuppression, writableStackTrace);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return this.errorCode;
    }
}
