import {of} from 'rxjs';
import {SinergiaFoldersCellComponent} from '../../../../components/sinergia-folders-cell/sinergia-folders-cell.component';

describe('Cella Cartelle con item completi della ricerca', () => {
  let component: SinergiaFoldersCellComponent;
  let paths: jasmine.SpyObj<any>;

  beforeEach(() => {
    paths = jasmine.createSpyObj('paths', ['pathFor']);
    paths.pathFor.and.returnValue(of([]));
    component = new SinergiaFoldersCellComponent(paths, {} as any, {} as any);
    component.path$.subscribe();
    paths.pathFor.calls.reset();
  });

  it('usa genitore e antenati della risposta autorizzata', () => {
    component.item = {
      sinergiaParentId: 'parent',
      sinergiaAncestors: ['root', 'parent'],
      permissions: {visible: ['folders']}
    };
    component.ngOnChanges();
    expect(paths.pathFor).toHaveBeenCalledWith('parent', ['root', 'parent']);
  });

  for (const item of [
    undefined,
    {sinergiaParentId: 'parent'},
    {sinergiaParentId: 'parent', permissions: {visible: []}},
    {sinergiaParentId: 'parent', permissions: {visible: 'folders'}}
  ]) {
    it('non risolve il genitore senza permessi espliciti validi: ' + JSON.stringify(item), () => {
      component.item = item;
      component.ngOnChanges();
      expect(paths.pathFor.calls.mostRecent().args[0]).toBeNull();
    });
  }

  it('non riusa il genitore precedente quando mancano i dati della nuova riga', () => {
    component.item = {sinergiaParentId: 'parent', permissions: {visible: ['folders']}};
    component.ngOnChanges();
    component.item = undefined;
    component.ngOnChanges();
    expect(paths.pathFor.calls.mostRecent().args[0]).toBeNull();
  });
});
