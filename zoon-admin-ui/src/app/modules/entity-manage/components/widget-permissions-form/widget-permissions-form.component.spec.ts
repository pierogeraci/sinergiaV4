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

  it('exposes the virtual tag permission as two independent controls', async () => {
    await setup(null);

    expect(component.permissionForm.get('tagAddable')).toBeTruthy();
    expect(component.permissionForm.get('tagRemovable')).toBeTruthy();
  });

  it('denies the tag permission by default on a new permission', async () => {
    await setup(null);

    expect(component.permissionForm.get('tagAddable')?.value).toBeFalse();
    expect(component.permissionForm.get('tagRemovable')?.value).toBeFalse();
  });

  it('sends the tag flags to the backend when creating a permission', async () => {
    await setup(null);

    component.permissionForm.patchValue({
      name: 'permessi_documento',
      label: 'Permessi Documento',
      tagAddable: true,
      tagRemovable: false
    });
    component.savePermission();

    const payload = permissionServiceSpy.saveNewPermission.calls.mostRecent().args[1] as any;
    expect(payload.tagAddable).toBeTrue();
    expect(payload.tagRemovable).toBeFalse();
  });

  it('reloads the tag flags of an existing permission into the form', async () => {
    await setup('permission-1', {
      id: 'permission-1',
      name: 'permessi_documento',
      label: 'Permessi Documento',
      entityId: ENTITY_ID,
      readableComponent: [],
      writableComponent: [],
      addableComponent: [],
      removableComponent: [],
      tagAddable: true,
      tagRemovable: true
    });

    expect(component.permissionForm.get('tagAddable')?.value).toBeTrue();
    expect(component.permissionForm.get('tagRemovable')?.value).toBeTrue();
  });

  it('keeps the tag flags when updating an existing permission', async () => {
    await setup('permission-1', {
      id: 'permission-1',
      name: 'permessi_documento',
      label: 'Permessi Documento',
      entityId: ENTITY_ID,
      tagAddable: false,
      tagRemovable: true
    });

    component.savePermission();

    const payload = permissionServiceSpy.updatePermission.calls.mostRecent().args[2] as any;
    expect(payload.tagAddable).toBeFalse();
    expect(payload.tagRemovable).toBeTrue();
  });
});
