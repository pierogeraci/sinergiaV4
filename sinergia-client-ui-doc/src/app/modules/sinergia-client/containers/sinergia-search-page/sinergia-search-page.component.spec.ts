import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {SinergiaSearchPageComponent} from './sinergia-search-page.component';
import {NAME_ENTITY_SEARCH_RESULT} from '../../config/config';

describe('SinergiaSearchPageComponent workflow states', () => {
  const stateFilter = {
    filterName: 'state',
    labelMultilingual: {it: 'Stato', en: 'State'},
    rsql: 'workflow_ended',
    type: 'checkbox',
    filterDataList: [
      {
        filterDataCatalog: {
          id: 16, key: 'open', rsql: '==false', selected: '0',
          labelDataMultilingual: {it: 'Etichetta A', en: 'Open'}
        }
      },
      {
        filterDataCatalog: {
          id: 17, key: 'closed', rsql: '==true', selected: '0',
          labelDataMultilingual: {it: 'Etichetta B', en: 'Closed'}
        }
      }
    ]
  };
  const otherFilter = {
    filterName: 'flag',
    labelMultilingual: {it: 'Flag', en: 'Flag'},
    rsql: 'flagged',
    type: 'checkbox',
    filterDataList: [{
      filterDataCatalog: {
        id: 18, key: 'enabled', rsql: '==enabled', selected: '0',
        labelDataMultilingual: {it: 'Abilitato', en: 'Enabled'}
      }
    }]
  };

  function createComponent(savedSettings?: any): any {
    const component: any = Object.create(SinergiaSearchPageComponent.prototype);
    const research = {state: stateFilter, flag: otherFilter};
    component._zStoreSrv = {
      getClientConfig: () => research,
      getAdvancedSearchSettings: () => savedSettings,
      setAdvancedSearchSettings: jasmine.createSpy('setAdvancedSearchSettings'),
      clearAdvancedSearchSettings: jasmine.createSpy('clearAdvancedSearchSettings'),
      setCurrentStateProperty: jasmine.createSpy('setCurrentStateProperty'),
      getEntitysState: () => undefined,
      bufferCurrentState: jasmine.createSpy('bufferCurrentState'),
      setEntitysState: jasmine.createSpy('setEntitysState')
    };
    component._translate = {instant: (key: string) => key};
    component._zClientSrv = {generateIdFilter: () => 0};
    component._sinergiaSrv = {executeNavigate: jasmine.createSpy('executeNavigate')};
    component.language = 'it';
    component.filters = {};
    component.filterNames = [];
    component.additional = {};
    component.generalForm = new UntypedFormGroup({searchText: new UntypedFormControl('')});
    component.entityControl = new UntypedFormControl('');
    component.scopeModeControl = new UntypedFormControl('all');
    component.includeSubfoldersControl = new UntypedFormControl(false);
    component.folderTypeControl = new UntypedFormControl('');
    component.folderScope = [];
    component.folderFields = [];
    component.fields = [];
    component.referenceControl = new UntypedFormControl('');
    component.referenceFields = [];
    component.referenceEntities = [];
    component.loadingReference = false;
    component.referenceError = false;
    component.loadingReferenceCatalog = false;
    component.pendingReference = null;
    component.entities = [];
    component.submitted = false;
    component.searching = false;
    component._zStoreSrv.getClientConfig = (key: string) =>
      key === 'research' ? research : {[NAME_ENTITY_SEARCH_RESULT]: {path: '/search-results'}};
    component.buildGeneralFilters();
    return component;
  }

  const stateControl = (component: any, index: number) =>
    component.generalForm.get(component.checkboxName('state', stateFilter.filterDataList[index]));

  it('selects both states from configuration even when neither is preset', () => {
    const component = createComponent();

    expect(stateControl(component, 0).value).toBeTrue();
    expect(stateControl(component, 1).value).toBeTrue();
    expect(component.isRequiredWorkflowState('state', stateFilter.filterDataList[0])).toBeTrue();
    expect(component.isRequiredWorkflowState('flag', otherFilter.filterDataList[0])).toBeFalse();
  });

  it('restores other saved filters but overrides saved state deselections', () => {
    const component = createComponent({
      general: {state_open: false, state_closed: false, flag_enabled: true, searchText: 'test'}
    });

    component.restoreSettings();

    expect(stateControl(component, 0).value).toBeTrue();
    expect(stateControl(component, 1).value).toBeTrue();
    expect(component.generalForm.get('flag_enabled').value).toBeTrue();
    expect(component.generalForm.get('searchText').value).toBe('test');
  });

  it('keeps both states selected after reset and restores other filters to defaults', () => {
    const component = createComponent();
    component.generalForm.get('flag_enabled').setValue(true);
    stateControl(component, 0).setValue(false);
    stateControl(component, 1).setValue(false);

    component.reset();

    expect(stateControl(component, 0).value).toBeTrue();
    expect(stateControl(component, 1).value).toBeTrue();
    expect(component.generalForm.get('flag_enabled').value).toBeFalse();
  });

  it('sends open and closed as a grouped OR while retaining other filters', () => {
    const component = createComponent();
    component.generalForm.get('flag_enabled').setValue(true);
    stateControl(component, 0).setValue(false);
    stateControl(component, 1).setValue(false);

    component.runSearch();

    const search = component._zStoreSrv.setEntitysState.calls.mostRecent().args[1].search;
    const saved = component._zStoreSrv.setAdvancedSearchSettings.calls.mostRecent().args[1].general;
    const states = search.filter((entry: any) => entry?.fieldName === 'taskSummary.status');
    expect(stateControl(component, 0).value).toBeTrue();
    expect(stateControl(component, 1).value).toBeTrue();
    expect(saved.state_open).toBeTrue();
    expect(saved.state_closed).toBeTrue();
    expect(states.map((entry: any) => entry.operationType)).toEqual(['NIN', 'IN']);
    expect(states.every((entry: any) =>
      entry.logicalCondition === 'OR_GROUPED' &&
      entry.value.includes('Completed') && entry.value.includes('Aborted')
    )).toBeTrue();
    expect(search.some((entry: any) => entry?.rsqlPF === 'flagged' && entry.rsqlSF === 'enabled')).toBeTrue();
  });
});
