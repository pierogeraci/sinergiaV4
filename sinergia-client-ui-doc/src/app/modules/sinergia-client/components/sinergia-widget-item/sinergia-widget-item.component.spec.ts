// Bootstrap the legacy module import cycle before importing a deep component.
import '../../../../sinergia.module';
import { SinergiaWidgetItemComponent } from './sinergia-widget-item.component';
import {throwError} from 'rxjs';

describe('SinergiaWidgetItemComponent', () => {
  let component: SinergiaWidgetItemComponent;

  beforeEach(() => {
    // Exercise the header's pure read methods without booting the item editor and its HTTP services.
    component = Object.create(SinergiaWidgetItemComponent.prototype);
    (component as any)._zFormValidationSrv = {
      getFieldValue: (value: any, name?: string) => {
        const first = Array.isArray(value) ? value[0] : value;
        const selected = name ? first?.[name] : first;
        return selected?.it ?? selected ?? '';
      }
    };
  });

  it('exposes only the persisted instance identifier', () => {
    component.item = {id: 'nav-uuid', details: {data: {jcrUUID: 'abc123'}}} as any;
    expect(component.instanceCode).toBe('abc123');
    component.item = {id: 'create_new', details: {data: {jcrUUID: 'abc123'}}} as any;
    expect(component.instanceCode).toBe('');
    component.item = {id: 'nav-uuid', details: {data: {}}} as any;
    expect(component.instanceCode).toBe('');
  });

  it('shows an explicit state when no workflow instance exists', () => {
    component.item = {details: {data: {workflow: []}}} as any;
    expect(component.hasWorkflowInstance()).toBeFalse();
    expect(component.getWorkflowState()).toBe('');
  });

  it('reads the active workflow node from the workflow property', () => {
    component.item = {
      details: {
        data: {workflow: [{state: 'Calcolo protocollo', instanceId: 42}]},
        workflowInstanceId: '42'
      }
    } as any;
    expect(component.hasWorkflowInstance()).toBeTrue();
    expect(component.getWorkflowState()).toBe('Calcolo protocollo');
  });

  it('uses the translated root label when the workflow state is empty', () => {
    component.item = {details: {
      data: {workflow: [{state: '', instanceId: 42}]},
      workflowStateMultilingualLabel: {it: 'Verifica'}
    }} as any;
    expect(component.getWorkflowState()).toBe('Verifica');
  });

  it('recognizes and labels a completed workflow separately from its final node', () => {
    component.item = {details: {
      data: {workflow: [{state: 'Fine approvata', instanceId: 42, status: 'Completed'}]},
      workflowInstanceId: '42'
    }} as any;
    expect(component.isWorkflowCompleted()).toBeTrue();
    expect(component.getWorkflowState()).toBe('Fine approvata');
  });

  it('does not treat an active workflow as completed', () => {
    component.item = {details: {
      data: {workflow: [{state: 'Verifica', instanceId: 42, status: 'Reserved'}]},
      workflowInstanceId: '42'
    }} as any;
    expect(component.isWorkflowCompleted()).toBeFalse();
  });

  it('does not treat invalid instance identifiers as started workflows', () => {
    for (const instanceId of [null, '', 'null', 0, -1, 'invalid']) {
      component.item = {details: {data: {workflow: [{instanceId}]}}} as any;
      expect(component.hasWorkflowInstance()).toBeFalse();
    }
  });

  it('keeps the item page open and shows nested server errors', () => {
    const back = jasmine.createSpy('back');
    (component as any)._location = {back};
    (component as any)._zStoreSrv = {getClientState: () => ({activePath: 'folders'})};
    (component as any)._zItemHttpSrv = {
      getItemDetails: () => throwError(() => ({
        status: 404,
        error: {message: '{"message":"Documento non trovato"}'}
      }))
    };
    component.item = {id: 'item-1', entityName: 'document'} as any;
    component.subscriptionCollection = {} as any;
    component.language = 'it';
    component.isLoading = false;

    component.getItemDetails();

    expect(component.itemLoadError).toBe('Documento non trovato');
    expect(component.isLoading).toBeFalse();
    expect(back).not.toHaveBeenCalled();
  });

  it('shows the HTTP status when the response has no readable message', () => {
    const message = (component as any).resolveItemLoadError({status: 403, error: {}});

    expect(message).toBe('Impossibile caricare il documento (HTTP 403).');
  });
});
