import { ComponentFixture, TestBed, waitForAsync } from '@angular/core/testing';
import { NO_ERRORS_SCHEMA, Pipe, PipeTransform } from '@angular/core';
import { BehaviorSubject, Subject } from 'rxjs';

import { SinergiaWidgetWorkplaceEntityComponent } from './sinergia-widget-workplace-entity.component';
import { SinergiaStoreService } from '../../../../services/sinergia-store.service';
import { SinergiaLocaleService } from '../../../../services/sinergia-locale.service';
import { SinergiaClientService } from '../../services';

@Pipe({ name: 'translate' })
class TranslatePipeStub implements PipeTransform {
  transform(value: string): string {
    return value;
  }
}

describe('SinergiaWidgetWorkplaceEntityComponent', () => {
  let component: SinergiaWidgetWorkplaceEntityComponent;
  let fixture: ComponentFixture<SinergiaWidgetWorkplaceEntityComponent>;

  // one subject per store path, keyed by the joined path
  let subjects: { [path: string]: Subject<any> };
  // widget configurations known to the fake store
  let widgets: { [key: string]: any };
  // entity filters already saved in the store, per widget
  let entitysState: { [key: string]: any };

  const subjectFor = (keys: string[]): Subject<any> => {
    const path = keys.join('.');
    if (!subjects[path]) {
      subjects[path] = new BehaviorSubject<any>(null);
    }
    return subjects[path];
  };

  const widgetConfig = (title: string) => ({
    icon: 'star',
    color: '#123456',
    titleMultilingual: { 'it-IT': title },
    subtitleMultilingual: { 'it-IT': title + ' subtitle' }
  });

  const storeStub = {
    getPropertySubject$: (keys: string[]) => subjectFor(keys).asObservable(),
    getWidgetConfig: (key: string) => widgets[key],
    getEntitysState: (key: string) => entitysState[key],
    setEntitysState: (key: string, value: any) => { entitysState[key] = value; },
    reissueEntitysStateCurrentValueByName: (_key: string) => undefined
  };

  beforeEach(waitForAsync(() => {
    subjects = {};
    widgets = {};
    entitysState = {};

    TestBed.configureTestingModule({
      declarations: [SinergiaWidgetWorkplaceEntityComponent, TranslatePipeStub],
      providers: [
        { provide: SinergiaStoreService, useValue: storeStub },
        { provide: SinergiaLocaleService, useValue: { getCurrentLanguage: () => 'it-IT' } },
        { provide: SinergiaClientService, useValue: { generateIdFilter: () => 1 } }
      ],
      schemas: [NO_ERRORS_SCHEMA]
    }).compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetWorkplaceEntityComponent);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    component.entityName = 'myItems';
    fixture.detectChanges();
    expect(component).toBeTruthy();
  });

  it('builds the unclean-mode configuration from the widget configuration of its own box', () => {
    component.entityName = 'myItems';
    widgets.myItems = widgetConfig('I miei item');
    fixture.detectChanges();

    subjectFor(['clientConfig', 'widgets', 'myItems']).next(widgets.myItems);

    expect(component.uncleanModeConfig).toBeTruthy();
    expect(component.uncleanModeConfig.entityName).toBe('myItems');
    expect(component.uncleanModeConfig.title).toBe('I miei item');
    expect(component.configError).toBeFalse();
  });

  it('flags a configuration error when the widget list is loaded without this box', () => {
    component.entityName = 'myFavoritesItems';
    fixture.detectChanges();

    // the whole widget configuration arrives, but it does not contain this widget
    subjectFor(['clientConfig', 'widgets']).next({ myItems: widgetConfig('I miei item') });

    expect(component.uncleanModeConfig).toBeUndefined();
    expect(component.configError).toBeTrue();
  });

  it('does not flag a configuration error when its own widget is present', () => {
    component.entityName = 'myFavoritesItems';
    widgets.myFavoritesItems = widgetConfig('I miei preferiti');
    fixture.detectChanges();

    subjectFor(['clientConfig', 'widgets', 'myFavoritesItems']).next(widgets.myFavoritesItems);
    subjectFor(['clientConfig', 'widgets']).next(widgets);

    expect(component.configError).toBeFalse();
    expect(component.uncleanModeConfig).toBeTruthy();
  });

  it('adds the widget scope marker to the default filters it creates', () => {
    component.entityName = 'myItems';
    fixture.detectChanges();

    subjectFor(['clientConfig', 'initConfig', 'entities']).next([
      { key: 'documento', labelMultilingual: { 'it-IT': 'Documento' } }
    ]);

    const saved = entitysState.myItems;
    expect(saved).toBeTruthy();
    const widgetMarker = saved.search.find((f: any) => !!f && f.rsqlPF === 'widget');
    expect(widgetMarker).toBeTruthy();
    expect(widgetMarker.rsqlSF).toBe('myItems');
  });

  it('reuses the filters already saved in the store instead of rebuilding them', () => {
    component.entityName = 'myItems';
    entitysState.myItems = { search: [] };
    const reissueSpy = spyOn(storeStub, 'reissueEntitysStateCurrentValueByName');
    const setSpy = spyOn(storeStub, 'setEntitysState');
    fixture.detectChanges();

    subjectFor(['clientConfig', 'initConfig', 'entities']).next([
      { key: 'documento', labelMultilingual: { 'it-IT': 'Documento' } }
    ]);

    expect(reissueSpy).toHaveBeenCalledWith('myItems');
    expect(setSpy).not.toHaveBeenCalled();
  });
});
