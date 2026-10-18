import {EditorSection, LayoutEditorStore} from './layout-editor.store';

function section(name: string, laptop: any[] = []): EditorSection {
  return {id: null, name, labelIT: name, labelEN: name, row: 0, mobile: [], tablet: [], laptop, desktop: []};
}

const field = (componentId: string, startingCol = 1, endingCol = 6) =>
  ({id: null, componentId, componentName: componentId, row: 0, startingCol, endingCol} as any);

describe('LayoutEditorStore', () => {
  let store: LayoutEditorStore;

  beforeEach(() => {
    store = new LayoutEditorStore();
    store.load([section('A'), section('B')]);
  });

  it('un layout appena caricato non ha modifiche né cronologia', () => {
    expect(store.isDirty).toBeFalse();
    expect(store.canUndo).toBeFalse();
    expect(store.canRedo).toBeFalse();
  });

  it('ogni modifica è annullabile e ripetibile', () => {
    store.setDeviceFields(0, 'laptop', [field('f1')]);
    expect(store.isDirty).toBeTrue();
    expect(store.sections[0].laptop.length).toBe(1);

    expect(store.undo()).toBeTrue();
    expect(store.sections[0].laptop.length).toBe(0);
    expect(store.isDirty).toBeFalse();
    expect(store.canRedo).toBeTrue();

    expect(store.redo()).toBeTrue();
    expect(store.sections[0].laptop.length).toBe(1);
    expect(store.isDirty).toBeTrue();
  });

  it('una nuova modifica dopo un annulla svuota il ripeti', () => {
    store.addSection(section('C'));
    store.undo();
    store.removeSection(1);
    expect(store.canRedo).toBeFalse();
    expect(store.sections.map(s => s.name)).toEqual(['A']);
  });

  it('non muta lo stato precedente: lo storico resta coerente', () => {
    const before = store.sections;
    store.setDeviceFields(1, 'laptop', [field('f1')]);
    expect(before[1].laptop.length).toBe(0);
    expect(store.sections[0]).toBe(before[0]);
  });

  it('modifiche a più sezioni in un solo passo di annulla', () => {
    store.setDeviceFields(0, 'laptop', [field('f1')]);
    store.updateSections({0: {laptop: []}, 1: {laptop: [field('f1')]}});
    store.undo();
    expect(store.sections[0].laptop.length).toBe(1);
    expect(store.sections[1].laptop.length).toBe(0);
  });

  it('sposta e rimuove sezioni ignorando indici non validi', () => {
    store.moveSection(0, 1);
    expect(store.sections.map(s => s.name)).toEqual(['B', 'A']);
    store.moveSection(0, -1);
    store.moveSection(1, 2);
    store.removeSection(5);
    expect(store.sections.map(s => s.name)).toEqual(['B', 'A']);
    store.undo();
    expect(store.sections.map(s => s.name)).toEqual(['A', 'B']);
    expect(store.canUndo).toBeFalse();
  });

  it('tornare allo stato salvato annulla le modifiche in sospeso', () => {
    store.moveSection(0, 1);
    store.moveSection(0, 1);
    expect(store.sections.map(s => s.name)).toEqual(['A', 'B']);
    expect(store.isDirty).toBeFalse();
  });

  it('dopo il salvataggio lo stato corrente è il riferimento', () => {
    store.addSection(section('C'));
    store.markSaved();
    expect(store.isDirty).toBeFalse();
    store.undo();
    expect(store.isDirty).toBeTrue();
  });

  it('caricare un layout azzera la cronologia', () => {
    store.addSection(section('C'));
    store.load([section('X')]);
    expect(store.canUndo).toBeFalse();
    expect(store.canRedo).toBeFalse();
    expect(store.isDirty).toBeFalse();
  });

  it('conserva al massimo HISTORY_LIMIT passi', () => {
    for (let i = 0; i < LayoutEditorStore.HISTORY_LIMIT + 10; i++) {
      store.addSection(section('S' + i));
    }
    let undone = 0;
    while (store.undo()) {
      undone++;
    }
    expect(undone).toBe(LayoutEditorStore.HISTORY_LIMIT);
    expect(store.sections.length).toBe(12);
  });
});
