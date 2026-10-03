import {CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA} from '@angular/core';
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {ReactiveFormsModule} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {of} from 'rxjs';

import {WidgetPermissionsFormComponent} from './widget-permissions-form.component';
import {PermissionHttpService} from '../../services/http-permission.service';
import {HttpEntityService} from '../../services/http-entity.service';
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';

describe('WidgetPermissionsFormComponent', () => {
  let component: WidgetPermissionsFormComponent;
  let fixture: ComponentFixture<WidgetPermissionsFormComponent>;
  let permissionServiceSpy: jasmine.SpyObj<PermissionHttpService>;
  let entityServiceSpy: jasmine.SpyObj<HttpEntityService>;

  const ENTITY_ID = 'entity-1';

  /**
   * Builds the testing module. `permissionId` null exercises the "new permission" flow,
   * a value exercises the "load existing permission" flow.
   */
  async function setup(permissionId: string | null, loadedPermission?: any): Promise<void> {
    permissionServiceSpy = jasmine.createSpyObj<PermissionHttpService>('PermissionHttpService', [
      'getPermission', 'saveNewPermission', 'updatePermission', 'deletePermission'
    ]);
    entityServiceSpy = jasmine.createSpyObj<HttpEntityService>('HttpEntityService', [
      'getAllComponentsReadWrite', 'getAllComponentsAddRem'
    ]);

    entityServiceSpy.getAllComponentsReadWrite.and.returnValue(of([]));
    entityServiceSpy.getAllComponentsAddRem.and.returnValue(of([]));
    permissionServiceSpy.getPermission.and.returnValue(of(loadedPermission ?? {} as any));
    permissionServiceSpy.saveNewPermission.and.returnValue(of({id: 'new-id', entityId: ENTITY_ID} as any));
    permissionServiceSpy.updatePermission.and.returnValue(of({id: permissionId, entityId: ENTITY_ID} as any));

    await TestBed.configureTestingModule({
      declarations: [WidgetPermissionsFormComponent],
      imports: [ReactiveFormsModule],
      providers: [
        {provide: PermissionHttpService, useValue: permissionServiceSpy},
        {provide: HttpEntityService, useValue: entityServiceSpy},
        {provide: ManageEntityMenuService, useValue: {setEntityMenu$: () => undefined}},
        {provide: MatDialog, useValue: {open: () => ({afterClosed: () => of(false)})}},
        {provide: Router, useValue: {url: `/entity-manage/${ENTITY_ID}/permission`, navigate: () => Promise.resolve(true)}},
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: of({
              get: (key: string) => (key === 'entityId' ? ENTITY_ID : permissionId)
            })
          }
        }
      ],
      schemas: [NO_ERRORS_SCHEMA, CUSTOM_ELEMENTS_SCHEMA]
    }).compileComponents();

    fixture = TestBed.createComponent(WidgetPermissionsFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('should create', async () => {
    await setup(null);
    expect(component).toBeTruthy();
  });

  // I tag non sono più configurabili nei permessi: la capability "tag" deriva dal flag
  // sinergiaTag sull'entità. Il form permessi non espone più tagAddable/tagRemovable.

  it('does not expose tag controls in the permission form', async () => {
    await setup(null);

    expect(component.permissionForm.get('tagAddable')).toBeNull();
    expect(component.permissionForm.get('tagRemovable')).toBeNull();
  });

  it('saves a new permission with name and label', async () => {
    await setup(null);

    component.permissionForm.patchValue({
      name: 'permessi_documento',
      label: 'Permessi Documento'
    });
    component.savePermission();

    const payload = permissionServiceSpy.saveNewPermission.calls.mostRecent().args[1] as any;
    expect(payload.name).toBe('permessi_documento');
    expect(payload.label).toBe('Permessi Documento');
  });

  it('loads an existing permission into the form', async () => {
    await setup('permission-1', {
      id: 'permission-1',
      name: 'permessi_documento',
      label: 'Permessi Documento',
      entityId: ENTITY_ID,
      readableComponent: [],
      writableComponent: [],
      addableComponent: [],
      removableComponent: []
    });

    expect(component.permissionForm.get('name')?.value).toBe('permessi_documento');
    expect(component.permissionForm.get('label')?.value).toBe('Permessi Documento');
  });

  it('shows and selects a multiple content even if the API omits its name', async () => {
    await setup('permission-1', {
      id: 'permission-1',
      entityId: ENTITY_ID,
      addableComponent: null
    });
    const fascicolo = {
      id: 'content-1',
      content: true,
      properties: false,
      structuredProperties: false,
      name: null,
      subName: null,
      enLabel: 'Fascicolo'
    } as any;
    component.allComponentsAddRem = [fascicolo];
    component.filterAutocomplete('', 'addableComponent');
    expect(component.filteredAddableComponents).toEqual([fascicolo]);
    expect(component.componentDisplayName(fascicolo)).toBe('Fascicolo');

    component.onSelect(fascicolo, 'addableComponent');
    expect(component.getSelectedComponents('addableComponent')).toEqual([fascicolo]);
    expect(component.filteredAddableComponents).toEqual([]);
  });

  it('updates an existing permission', async () => {
    await setup('permission-1', {
      id: 'permission-1',
      name: 'permessi_documento',
      label: 'Permessi Documento',
      entityId: ENTITY_ID
    });

    component.savePermission();

    expect(permissionServiceSpy.updatePermission).toHaveBeenCalled();
  });
});
