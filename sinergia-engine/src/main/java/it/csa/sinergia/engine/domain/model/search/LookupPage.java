package it.csa.sinergia.engine.domain.model.search;

import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import java.util.List;

public record LookupPage(List<ItemDTO> items, boolean lastPage, String cursor) {}
