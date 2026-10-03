package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.GroupDto;

public interface InputObj2DomainObjMapper<T, U> {

    U inputRequestObj2DomainObj(T inputRequest);

    T domainObj2InputRequestObj(U domainObject);


}
