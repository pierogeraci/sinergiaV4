package it.csa.sinergia.engine.infrastructure.rest.data.response.search;

import lombok.Data;

import java.util.List;

@Data
public class SearchResults<T> {
    private List<T> items;
    private long totalElements;
    private int totalPages;
    private int pageSize;
    private int pageNumber;

}
