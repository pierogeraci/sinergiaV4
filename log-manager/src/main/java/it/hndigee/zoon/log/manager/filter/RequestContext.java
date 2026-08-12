package it.hndigee.zoon.log.manager.filter;

import it.hndigee.zoon.log.manager.utils.ConstantsDoc;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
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