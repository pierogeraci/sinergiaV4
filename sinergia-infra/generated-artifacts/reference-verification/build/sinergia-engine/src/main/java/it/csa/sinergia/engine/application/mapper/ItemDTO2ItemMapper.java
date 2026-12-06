package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.springframework.stereotype.Component;

@Component
public class ItemDTO2ItemMapper implements InputObj2DomainObjMapper<ItemDTO, Item> {
    @Override
    public Item inputRequestObj2DomainObj(ItemDTO itemDTO) {
        return new Item(itemDTO);
    }

    @Override
    public ItemDTO domainObj2InputRequestObj(Item domainObject) {
        return null;
    }
}
