import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetEntityComponent } from './zoon-widget-entity.component';
import { NAME_ENTITY_SEARCH_RESULT } from '../../config/config';

describe('ZoonWidgetEntityComponent', () => {
  let component: ZoonWidgetEntityComponent;
  let fixture: ComponentFixture<ZoonWidgetEntityComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetEntityComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetEntityComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});

describe('entity tab filters after an earlier advanced search', () => {
  it('removes only leaked search terms, keeping the entity tab filters', () => {
    const component: any = Object.create(ZoonWidgetEntityComponent.prototype);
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
    const component: any = Object.create(ZoonWidgetEntityComponent.prototype);
    component.entityName = NAME_ENTITY_SEARCH_RESULT;
    const filters: any = {search: [[{type: 'general', rsqlPF: 'general', rsqlSF: 'prova'}]]};

    expect(component.removeLeakedSearchFromEntityTab(filters)).toBeNull();
  });
});
