package it.csa.sinergia.engine.infrastructure.mapper;

import java.io.IOException;

public interface DomainObj2OutputObjMapper<T, U> {

    U domainObj2OutputObject(T domain) throws IOException;

    T outputObj2DomainObj(U entity);


}
