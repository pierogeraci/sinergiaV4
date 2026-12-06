import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetEntityComponent } from './sinergia-widget-entity.component';
import { NAME_ENTITY_SEARCH_RESULT } from '../../config/config';

describe('SinergiaWidgetEntityComponent', () => {
  let component: SinergiaWidgetEntityComponent;
  let fixture: ComponentFixture<SinergiaWidgetEntityComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetEntityComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetEntityComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('resizes only data columns in the enabled lists', () => {
    component.enableColumnResize = true;
    component.tableConfig = {
      title: {name: 'title', type: 'string'},
      openItem: {name: 'openItem', type: 'openItem'}
    } as any;

    expect(component.isResizableColumn('title')).toBeTrue();
    expect(component.isResizableColumn('openItem')).toBeFalse();
    const event = {
      key: 'ArrowRight',
      preventDefault: jasmine.createSpy('preventDefault'),
      stopPropagation: jasmine.createSpy('stopPropagation')
    } as any;
    component.resizeColumnByKeyboard(event, 'title');

    expect(component.columnWidth('title')).toBe(156);
    expect(event.preventDefault).toHaveBeenCalled();
  });

  it('offers only custom and delete actions in the recent-list toolbar', () => {
    const toolbarComponent: any = Object.create(SinergiaWidgetEntityComponent.prototype);
    toolbarComponent.showCommonActionsInToolbar = true;
    toolbarComponent.selectionGroup = {
      multipleSelection: {
        selection: {
          selected: [{
            actions: [
              {name: 'CUSTOM', actionType: 'CUSTOM', hidden: false, disabled: false},
              {name: 'DELETE', actionType: 'ELIMINA', hidden: false, disabled: false},
              {name: 'SAVE', actionType: 'SALVA', hidden: false, disabled: false}
            ]
          }]
        }
      }
    };

    toolbarComponent.findCommonActions('multipleSelection');

    expect(toolbarComponent.commonActions.map((action: any) => action.name)).toEqual(['CUSTOM', 'DELETE']);
  });
});

describe('entity tab filters after an earlier advanced search', () => {
  it('removes only leaked search terms, keeping the entity tab filters', () => {
    const component: any = Object.create(SinergiaWidgetEntityComponent.prototype);
    component.entityName = 'Archivio';
    const entityFilter = {type: 'system', rsqlPF: 'entity', rsqlSF: 'Archivio'};
    const customFilter = {type: 'custom', rsqlPF: 'titolo', rsqlSF: 'cartella'};
    const filters: any = {
      searchId: 'old-search',
      search: [entityFilter, 'AND', customFilter, 'AND', [
        {type: 'general', rsqlPF: 'general', rsqlSF: 'prova'},
        'OR',
        {type: 'general', rsqlPF: 'generalTAG', rsqlSF: 'prova'}
      ]]
    };

    const restored = component.removeLeakedSearchFromEntityTab(filters);

    expect(restored.search).toEqual([entityFilter, 'AND', customFilter]);
    expect(restored.searchId).toBeNull();
    expect(filters.search).toHaveSize(5);
  });

  it('leaves the real search-results filters alone', () => {
    const component: any = Object.create(SinergiaWidgetEntityComponent.prototype);
    component.entityName = NAME_ENTITY_SEARCH_RESULT;
    const filters: any = {search: [[{type: 'general', rsqlPF: 'general', rsqlSF: 'prova'}]]};

    expect(component.removeLeakedSearchFromEntityTab(filters)).toBeNull();
  });
});

describe('workplace task-list refresh', () => {
  it('keeps the manual refresh action available with the current filters', () => {
    const component: any = Object.create(SinergiaWidgetEntityComponent.prototype);
    const filters: any = {
      searchId: 'current-search',
      limit: '100',
      search: [{type: 'system', rsqlPF: 'widget', rsqlSF: 'myItems'}]
    };
    component.appliedFilters = filters;
    component.flagViewNotification = false;
    component.labelFilterApplied = {labelPeriodUpdate: 'old refresh label'};
    component.refreshTimer = jasmine.createSpy('refreshTimer');
    component.updateListParams = jasmine.createSpy('updateListParams');
    component.receiveFilters = jasmine.createSpy('receiveFilters');

    component.doRefreshData();

    expect(component.flagViewNotification).toBeTrue();
    expect(component.refreshTimer).toHaveBeenCalled();
    expect(component.updateListParams).toHaveBeenCalledWith('refresh');
    expect(component.appliedFilters.limit).toBe('100');
    expect(component.appliedFilters.search).toEqual(filters.search);
    expect(component.labelFilterApplied.labelPeriodUpdate).toBe('');
    expect(component.receiveFilters).toHaveBeenCalledWith(component.appliedFilters);
  });
});
