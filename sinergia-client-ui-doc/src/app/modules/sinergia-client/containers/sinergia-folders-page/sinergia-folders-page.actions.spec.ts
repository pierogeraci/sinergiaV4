import {of, Subject} from 'rxjs';

import {SinergiaFoldersPageComponent} from './sinergia-folders-page.component';
import {IFolderCommonActionRequest, IFolderNode} from './sinergia-folders.models';

describe('SinergiaFoldersPageComponent bulk actions', () => {
  let component: SinergiaFoldersPageComponent;
  let sdk: jasmine.SpyObj<any>;
  let actionHttp: jasmine.SpyObj<any>;
  let tree: jasmine.SpyObj<any>;

  const folder = {id: 'folder-1', entityName: 'cartella'} as IFolderNode;
  const request: IFolderCommonActionRequest = {
    entityName: 'documento',
    action: {
      name: 'ELIMINA',
      actionType: 'ELIMINA',
      confirmationMessage: '',
      labelMultilingual: {it: 'Elimina', en: 'Delete'},
      required: []
    } as any,
    items: [
      {data: {jcrUUID: 'item-1'}, actions: []},
      {data: {jcrUUID: 'item-2'}, actions: []}
    ]
  };

  beforeEach(() => {
    sdk = jasmine.createSpyObj('SinergiaSdkService', ['openConfirmDialog']);
    actionHttp = jasmine.createSpyObj('SinergiaWidgetEntityHttpService', ['runMultiAction']);
    tree = jasmine.createSpyObj('SinergiaFoldersTreeComponent', ['adjustItemCount']);
    component = new SinergiaFoldersPageComponent(
      {} as any,
      {} as any,
      {} as any,
      {} as any,
      {} as any,
      sdk,
      actionHttp,
      {executeActionValidity: () => true} as any,
      {viewSnackBar: () => undefined} as any,
      {instant: (_key: string, params: {count: number}) => `delete ${params.count}`} as any,
      {setFolderPath: () => undefined} as any
    );
    (component as any).selected = folder;
    (component as any).tree = tree;
    (component as any)._zClientHttpSrv = {invalidateFolderChildren: jasmine.createSpy('invalidateFolderChildren')};
    (component as any).children$ = new Subject<IFolderNode>();
    (component as any).destroy$ = new Subject<void>();
    (component as any)._zWidgetEntitySrv = {executeActionValidity: () => true};
    (component as any)._translate = {instant: (_key: string, params: {count: number}) => `delete ${params.count}`};
    actionHttp.runMultiAction.and.returnValue(of({status: 'COMPLETED', requestedCount: 2, succeededCount: 2, failedCount: 0, results: []}));
  });

  it('chiede conferma e invia id e collection per una cancellazione multipla', async () => {
    sdk.openConfirmDialog.and.returnValue(Promise.resolve(true));

    await component.runFolderCommonAction(request);

    expect(sdk.openConfirmDialog).toHaveBeenCalledWith(
      'sinergia-client.widget-item.title-confirm',
      {it: 'delete 2', en: 'delete 2'},
      'zs-bg-red'
    );
    expect(actionHttp.runMultiAction).toHaveBeenCalledWith('ELIMINA', [
      {id: 'item-1', entityName: 'documento'},
      {id: 'item-2', entityName: 'documento'}
    ]);
    expect(tree.adjustItemCount).toHaveBeenCalledWith('folder-1', -2);
    expect(component.bulkActionRunning).toBeFalse();
  });

  it('non esegue la cancellazione se la conferma viene annullata', async () => {
    sdk.openConfirmDialog.and.returnValue(Promise.resolve(false));

    await component.runFolderCommonAction(request);

    expect(actionHttp.runMultiAction).not.toHaveBeenCalled();
    expect(tree.adjustItemCount).not.toHaveBeenCalled();
  });
});
