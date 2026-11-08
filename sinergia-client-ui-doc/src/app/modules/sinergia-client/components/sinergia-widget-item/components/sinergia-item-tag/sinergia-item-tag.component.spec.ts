import {SinergiaItemTagComponent} from './sinergia-item-tag.component';
import {of} from 'rxjs';

/**
 * Il dialog dei tag riceve i permessi effettivi del permesso virtuale 'tag' risolto dal
 * backend. Aggiunta/associazione e rimozione sono permessi distinti, quindi il dialog non
 * deve mai eseguire l'operazione non consentita, nemmeno tramite il salvataggio massivo
 * della lista (che rimuove i tag deselezionati).
 *
 * Il componente esegue chiamate HTTP nel costruttore: si istanzia direttamente con dipendenze
 * finte invece di usare il TestBed, per non dover montare l'intero modulo del client.
 */
describe('SinergiaItemTagComponent - permessi tag', () => {
  const ITEM_ID = 'jcr-uuid-1';
  // Il server risolve l'item sulla collection delle istanze, non sul nome dell'entità.
  const COLLECTION_NAME = 'DocumentoInstances';

  let httpSpy: any;
  let tagsListManageSpy: any;

  /**
   * @param permissions permessi effettivi del tag; undefined simula il vecchio contratto
   *                    (solo id dell'item) che non concede nulla.
   */
  function buildComponent(permissions?: { addable?: boolean, removable?: boolean }): SinergiaItemTagComponent {
    httpSpy = jasmine.createSpyObj('SinergiaWidgetItemHttpService', [
      'getTagsAll', 'getItemAllTags', 'getNewItemsTags', 'getAssociateItemTag', 'deleteItemTag'
    ]);
    httpSpy.getTagsAll.and.returnValue(of([]));
    httpSpy.getItemAllTags.and.returnValue(of([]));
    httpSpy.getNewItemsTags.and.returnValue(of({} as any));
    httpSpy.getAssociateItemTag.and.returnValue(of({} as any));
    httpSpy.deleteItemTag.and.returnValue(of({} as any));

    tagsListManageSpy = jasmine.createSpyObj('SinergiaTagsListsManageService', ['setItemTagsList']);

    const data = permissions === undefined
      ? ITEM_ID
      : {itemId: ITEM_ID, collectionName: COLLECTION_NAME, permissions};

    const component = new SinergiaItemTagComponent(
      {close: () => undefined} as any,
      data as any,
      {} as any,
      httpSpy,
      tagsListManageSpy,
      {closeAll: () => undefined} as any
    );
    // getTagsAll() del costruttore ha già popolato la lista: si sostituisce con una lista nota
    component.tagList = [
      {name: 'urgente', checked: true} as any,
      {name: 'archiviato', checked: false} as any
    ];
    return component;
  }

  it('con solo addable associa i tag spuntati e non rimuove quelli deselezionati', () => {
    const component = buildComponent({addable: true, removable: false});
    component.tagList[0].checked = true;
    component.tagList[1].checked = false;

    component.addTagToList();

    expect(httpSpy.getAssociateItemTag).toHaveBeenCalledTimes(1);
    expect(httpSpy.deleteItemTag).not.toHaveBeenCalled();
  });

  it('con solo removable rimuove i tag deselezionati e non ne associa di nuovi', () => {
    const component = buildComponent({addable: false, removable: true});
    // 'archiviato' è già associato all'item: il delta lo rimuove perché deselezionato.
    // 'urgente' è spuntato ma addable=false: il guard di permesso blocca l'aggiunta.
    component.itemTagsList = [{name: 'archiviato'} as any];
    component.tagList[0].checked = true;   // urgente – non associato, addable=false → nessuna chiamata
    component.tagList[1].checked = false;  // archiviato – associato, deselezionato → va rimosso

    component.addTagToList();

    expect(httpSpy.getAssociateItemTag).not.toHaveBeenCalled();
    expect(httpSpy.deleteItemTag).toHaveBeenCalledTimes(1);
  });

  it('senza permessi non esegue alcuna operazione sui tag', () => {
    const component = buildComponent({addable: false, removable: false});

    component.addTagToList();
    component.associateItemTag(component.tagList[1]);
    component.removeItemTag(component.tagList[0]);
    component.searchedValue = 'nuovo-tag';
    component.insertTag();

    expect(httpSpy.getAssociateItemTag).not.toHaveBeenCalled();
    expect(httpSpy.deleteItemTag).not.toHaveBeenCalled();
    expect(httpSpy.getNewItemsTags).not.toHaveBeenCalled();
  });

  it('la creazione di un nuovo tag richiede il permesso di aggiunta', () => {
    const component = buildComponent({addable: true, removable: false});
    component.searchedValue = 'nuovo-tag';

    component.insertTag();

    // La collection va propagata: senza di essa il server rifiuta la creazione del tag.
    expect(httpSpy.getNewItemsTags).toHaveBeenCalledWith('nuovo-tag', ITEM_ID, COLLECTION_NAME);
  });

  it('propaga la collection anche quando associa un tag esistente', () => {
    const component = buildComponent({addable: true, removable: false});

    component.associateItemTag(component.tagList[1]);

    expect(httpSpy.getAssociateItemTag).toHaveBeenCalledWith(component.tagList[1], ITEM_ID, COLLECTION_NAME);
  });

  it('la checkbox è abilitata solo per l\'operazione consentita dal permesso', () => {
    const onlyAdd = buildComponent({addable: true, removable: false});
    expect(onlyAdd.canToggleTag(onlyAdd.tagList[0])).toBeFalse();  // già associato: sarebbe una rimozione
    expect(onlyAdd.canToggleTag(onlyAdd.tagList[1])).toBeTrue();   // non associato: è un'aggiunta

    const onlyRemove = buildComponent({addable: false, removable: true});
    expect(onlyRemove.canToggleTag(onlyRemove.tagList[0])).toBeTrue();
    expect(onlyRemove.canToggleTag(onlyRemove.tagList[1])).toBeFalse();
  });

  it('accetta il vecchio contratto con il solo id item senza concedere permessi', () => {
    const component = buildComponent();

    expect(component.itemId).toBe(ITEM_ID);
    expect(component.canAddTag).toBeFalse();
    expect(component.canRemoveTag).toBeFalse();
  });

  // -----------------------------------------------------------------------
  // Diff logic: addTagToList deve operare solo sui delta rispetto allo stato
  // corrente, non su tutti i tag della lista.
  // -----------------------------------------------------------------------

  it('non re-associa i tag già presenti nell\'item anche se spuntati', () => {
    const component = buildComponent({addable: true, removable: true});
    // 'urgente' è già associato all'item
    component.itemTagsList = [{name: 'urgente'} as any];
    component.tagList[0].checked = true;   // urgente – già associato, rimane spuntato
    component.tagList[1].checked = false;  // archiviato – non associato, rimane deselezionato

    component.addTagToList();

    // Nessuna modifica: nessun delta
    expect(httpSpy.getAssociateItemTag).not.toHaveBeenCalled();
    expect(httpSpy.deleteItemTag).not.toHaveBeenCalled();
  });

  it('non rimuove tag non associati all\'item anche se deselezionati', () => {
    const component = buildComponent({addable: true, removable: true});
    // L'item non ha tag
    component.itemTagsList = [];
    component.tagList[0].checked = false;
    component.tagList[1].checked = false;

    component.addTagToList();

    expect(httpSpy.deleteItemTag).not.toHaveBeenCalled();
    expect(httpSpy.getAssociateItemTag).not.toHaveBeenCalled();
  });

  it('associa solo i tag nuovi e rimuove solo quelli dismessi', () => {
    const component = buildComponent({addable: true, removable: true});
    // 'urgente' era già associato; 'archiviato' è nuovo
    component.itemTagsList = [{name: 'urgente'} as any];
    component.tagList[0].checked = false;  // urgente – va rimosso
    component.tagList[1].checked = true;   // archiviato – va aggiunto

    component.addTagToList();

    expect(httpSpy.deleteItemTag).toHaveBeenCalledTimes(1);
    expect(httpSpy.deleteItemTag).toHaveBeenCalledWith(component.tagList[0], ITEM_ID);
    expect(httpSpy.getAssociateItemTag).toHaveBeenCalledTimes(1);
    expect(httpSpy.getAssociateItemTag).toHaveBeenCalledWith(component.tagList[1], ITEM_ID, COLLECTION_NAME);
  });
});
