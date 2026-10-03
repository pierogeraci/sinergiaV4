package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;
import org.bson.types.ObjectId;

import java.io.IOException;

/**
 * Gli ObjectId della gerarchia viaggiano come 24 cifre esadecimali, non come il
 * bean BSON (timestamp/date): quest'ultimo perde i byte che identificano l'item.
 */
public class ObjectIdHexDeserializer extends JsonDeserializer<ObjectId> {
    @Override
    public ObjectId deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getValueAsString();
        if (value == null || !ObjectId.isValid(value)) {
            throw JsonMappingException.from(parser, "Hierarchy ID must be a 24-character hexadecimal ObjectId");
        }
        return new ObjectId(value);
    }
}