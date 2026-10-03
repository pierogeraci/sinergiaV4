package it.csa.sinergia.communicator.filter;

import it.csa.sinergia.communicator.utils.ConstantsDoc;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public class RequestContext {

    public static final String REQUEST_HEADER_NAME = "transaction.id";
    private static final ThreadLocal<RequestContext> CONTEXT = new ThreadLocal<>();
    private String txId;

    public static RequestContext getContext() {
        RequestContext result = CONTEXT.get();
        if (result == null) {
            result = new RequestContext();
            CONTEXT.set(result);
        }
        return result;
    }

    public String getTxId() {
        return txId;
    }

    public void settxId(String txId) {
        this.txId = txId;
    }

}
