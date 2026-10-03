import {SinergiaWidgetAdvancedSearchComponent} from './sinergia-widget-advanced-search.component';
import {NAME_ENTITY_SEARCH_RESULT, SINERGIA_FILTER_SELECT_DEFAULT_VALUE} from '../../config/config';

describe('SinergiaWidgetAdvancedSearchComponent text search', () => {
  function createComponent(searchText: string, selectedEntity = SINERGIA_FILTER_SELECT_DEFAULT_VALUE): {component: any; setFilters: jasmine.Spy} {
    const component: any = Object.create(SinergiaWidgetAdvancedSearchComponent.prototype);
    const entityOption = {
      filterDataCatalog: {key: selectedEntity, rsql: '==' + selectedEntity}
    };
    const controls: any = {
      entity: {value: entityOption},
      searchText: {value: searchText}
    };
    component.sinergiaForm = {
      get: (name: string) => controls[name],
      getRawValue: () => ({entity: entityOption, searchText})
    };
    component.data = 'testo precedente';
    component.filters = {entity: {type: 'combobox', rsql: 'entity'}};
    component.entities = [
      {key: 'Documento', labelMultilingual: {it: 'Documenti', en: 'Documents'}},
      {key: 'Fascicolo', labelMultilingual: {it: 'Fascicoli', en: 'Folders'}}
    ];
    component.widgets = {[NAME_ENTITY_SEARCH_RESULT]: {path: '/searchResults'}};
    component.setLabelMultilingualFilter = () => ({it: 'Documenti', en: 'Documents'});
    component.zClientSrv = {generateIdFilter: () => 1, addExternalEntity: jasmine.createSpy('addExternalEntity')};
    const setFilters = jasmine.createSpy('setEntitysState');
    component._zStoreSrv = {
      bufferCurrentState: () => {},
      getEntitysState: () => undefined,
      setAdvancedSearchSettings: () => {},
      setEntitysState: setFilters,
      setCurrentStateProperty: jasmine.createSpy('setCurrentStateProperty')
    };
    component.closeFilter = () => {};
    component._sinergiaSrv = {executeNavigate: jasmine.createSpy('executeNavigate')};
    return {component, setFilters};
  }

  it('uses the text typed in the advanced dialog instead of the earlier header text', () => {
    const {component, setFilters} = createComponent('testo nuovo');

    component.getEntitySearchPaged();

    const filters = setFilters.calls.mostRecent().args[1].search;
    const general = filters.find((filter: any) =>
      filter && !Array.isArray(filter) && filter.rsqlPF === 'general'
    );
    expect(general.rsqlSF).toBe('testo nuovo');
  });

  it('keeps advanced filters usable without a text query', () => {
    const {component, setFilters} = createComponent('');

    component.getEntitySearchPaged();

    const filters = setFilters.calls.mostRecent().args[1].search;
    expect(JSON.stringify(filters)).not.toContain('testo precedente');
    expect(JSON.stringify(filters)).not.toContain('"rsqlPF":"general"');
  });

  it('shows results in the search list when a folder entity is selected', () => {
    const {component, setFilters} = createComponent('prova', 'Fascicolo');

    component.getEntitySearchPaged();

    const entityFilter = setFilters.calls.mostRecent().args[1].search.find(
      (filter: any) => filter?.rsqlPF === 'entity'
    );
    expect(entityFilter.rsqlSF).toBe('Fascicolo');
    expect(setFilters).toHaveBeenCalledWith(NAME_ENTITY_SEARCH_RESULT, jasmine.any(Object));
    expect(component._zStoreSrv.setCurrentStateProperty).toHaveBeenCalledWith('entityName', NAME_ENTITY_SEARCH_RESULT);
    expect(component._sinergiaSrv.executeNavigate).toHaveBeenCalledWith('/searchResults');
    expect(component.zClientSrv.addExternalEntity).not.toHaveBeenCalled();
  });
});