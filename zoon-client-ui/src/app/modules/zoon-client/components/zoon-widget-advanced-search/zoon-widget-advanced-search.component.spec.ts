import {ZoonWidgetAdvancedSearchComponent} from './zoon-widget-advanced-search.component';
import {NAME_ENTITY_SEARCH_RESULT, ZOON_FILTER_SELECT_DEFAULT_VALUE} from '../../config/config';

describe('ZoonWidgetAdvancedSearchComponent text search', () => {
  function createComponent(searchText: string): {component: any; setFilters: jasmine.Spy} {
    const component: any = Object.create(ZoonWidgetAdvancedSearchComponent.prototype);
    const entityOption = {
      filterDataCatalog: {key: ZOON_FILTER_SELECT_DEFAULT_VALUE, rsql: '==0'}
    };
    const controls: any = {
      entity: {value: entityOption},
      searchText: {value: searchText}
    };
    component.zoonForm = {
      get: (name: string) => controls[name],
      getRawValue: () => ({entity: entityOption, searchText})
    };
    component.data = 'testo precedente';
    component.filters = {entity: {type: 'combobox', rsql: 'entity'}};
    component.entities = [{key: 'Documento', labelMultilingual: {it: 'Documenti', en: 'Documents'}}];
    component.widgets = {[NAME_ENTITY_SEARCH_RESULT]: {path: '/searchResults'}};
    component.setLabelMultilingualFilter = () => ({it: 'Documenti', en: 'Documents'});
    component.zClientSrv = {generateIdFilter: () => 1};
    const setFilters = jasmine.createSpy('setEntitysState');
    component._zStoreSrv = {
      bufferCurrentState: () => {},
      getEntitysState: () => undefined,
      setAdvancedSearchSettings: () => {},
      setEntitysState: setFilters,
      setCurrentStateProperty: () => {}
    };
    component.closeFilter = () => {};
    component._zoonSrv = {executeNavigate: () => {}};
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
});