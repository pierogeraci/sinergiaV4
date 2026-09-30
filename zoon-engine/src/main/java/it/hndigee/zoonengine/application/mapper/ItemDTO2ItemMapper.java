package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ItemDTO;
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
