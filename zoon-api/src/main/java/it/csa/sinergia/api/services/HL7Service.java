package it.csa.sinergia.api.services;

import ca.uhn.hl7v2.HL7Exception;
import it.csa.sinergia.api.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_HL7}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface HL7Service {

    /**
     * {@value ConstantsDoc#METHOD_HL7}
     *
     * @param messageHL7 {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object hl7(String messageHL7) throws
            HL7Exception, InterruptedException;

    /**
     * {@value ConstantsDoc#METHOD_HL7}
     *
     * @param hl7Message {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object hl7mllp(String hl7Message) throws HL7Exception;

}
