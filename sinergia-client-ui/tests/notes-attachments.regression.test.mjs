// Isolated class tests: real Angular/RxJS, without importing the app entrypoint.
import '@angular/compiler';
import * as angular from '@angular/core';
import * as angularHttp from '@angular/common/http';
import {readFileSync} from 'node:fs';
import {createRequire} from 'node:module';
import {dirname, resolve} from 'node:path';
import {fileURLToPath} from 'node:url';
import vm from 'node:vm';
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {of, Subject, throwError} from 'rxjs';

const require = createRequire(import.meta.url);
const ts = require('typescript');
const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const directory = 'src/app/modules/sinergia-client/components/sinergia-widget-item/components/sinergia-notes-attachs';

function load(relative) {
  const source = readFileSync(resolve(root, relative), 'utf8');
  const {outputText} = ts.transpileModule(source, {
    compilerOptions: {target: ts.ScriptTarget.ES2020, module: ts.ModuleKind.CommonJS,
      experimentalDecorators: true, emitDecoratorMetadata: false}
  });
  const exports = {};
  vm.runInNewContext(outputText, {
    exports, console, FormData,
    require: name => {
      if (name === '@angular/core') return angular;
      if (name === '@angular/common/http') return angularHttp;
      if (name.endsWith('/config/config')) return {
        MAX_SIZE_NOTE: 26214400, NAME_PERMISSION_NOTES_SYSTEM: 'sinergiaNote',
        NAME_PERMISSION_ATTACHMENT_SYSTEM: 'sinergiaAttachment'
      };
      if (name.startsWith('.')) return {};
      return require(name);
    }
  }, {filename: relative});
  return exports;
}

const {SinergiaNotesAttachsComponent} = load(`${directory}/sinergia-notes-attachs.component.ts`);
const {SinergiaNotesAttachsHttpService} = load(`${directory}/services/sinergia-notes-attachs-http.service.ts`);

function fixture(http) {
  const component = new SinergiaNotesAttachsComponent(http, {}, {}, {
    getIconFromExtension: () => 'attachment'
  }, {});
  component.item = {data: {jcrUUID: 'parent', entityJcrName: 'progetto'}};
  component.permissionStructuredNotes = {visible: true};
  component.permissionStructuredFiles = {visible: true};
  return component;
}

test('upload keeps the spinner on until the refreshed attachment list arrives', () => {
  const uploaded = new Subject();
  const refreshed = new Subject();
  const component = fixture({uploadItemsAttachs: () => uploaded, getNotesAttachs: () => refreshed});
  component.doUploadFile({target: {files: [{name: 'test.txt', size: 1}]}});
  uploaded.next(true);
  assert.equal(component.isLoading, true);
  refreshed.next([{itemId: 'file', entityName: 'sinergiaAttachment', originalFilename: 'test.txt'}]);
  assert.equal(component.isLoading, false);
  assert.equal(component.notesAttachsList[0].jcrUUID, 'file');
});

test('an older read cannot replace the list refreshed after upload', () => {
  const oldRead = new Subject();
  const latestRead = new Subject();
  let count = 0;
  const component = fixture({getNotesAttachs: () => count++ === 0 ? oldRead : latestRead,
    uploadItemsAttachs: () => of(true)});
  component.getNotesAttachs();
  component.doUploadFile({target: {files: [{name: 'test.txt', size: 1}]}});
  latestRead.next([{itemId: 'file', entityName: 'sinergiaAttachment'}]);
  oldRead.next([]);
  assert.equal(component.notesAttachsList.length, 1);
  assert.equal(component.notesAttachsList[0].jcrUUID, 'file');
});

test('attachment delete uses the controller noteId header and refreshes after success', () => {
  let headers;
  let refreshes = 0;
  const service = new SinergiaNotesAttachsHttpService({
    delete: (_url, options) => { headers = options.headers; return of(true); }
  }, {getItemsAttachs: () => '/sinergia-client/items/attachs/'}, {}, {});
  const component = fixture({
    getDeleteItemsAttachs: payload => service.getDeleteItemsAttachs(payload),
    getNotesAttachs: () => { refreshes++; return of([]); }
  });
  component.deleteItemsAttachs({jcrUUID: 'attachment'});
  assert.equal(headers.get('itemId'), 'parent');
  assert.equal(headers.get('noteId'), 'attachment');
  assert.equal(headers.get('collectionName'), 'progettoInstances');
  assert.equal(headers.has('attachId'), false);
  assert.equal(refreshes, 1);
});

test('a failed delete keeps the visible row and does not refresh as if deleted', () => {
  let refreshes = 0;
  const component = fixture({getDeleteItemsAttachs: () => throwError(() => new Error('denied')),
    getNotesAttachs: () => { refreshes++; return of([]); }});
  component.notesAttachsList = [{jcrUUID: 'attachment'}];
  component.deleteItemsAttachs({jcrUUID: 'attachment'});
  assert.equal(component.notesAttachsList.length, 1);
  assert.equal(component.isLoading, false);
  assert.equal(refreshes, 0);
});

test('saving a note closes its editor only after successful creation and reloads the list', () => {
  const created = new Subject();
  const component = fixture({getInsertNewItemsNotes: () => created,
    getNotesAttachs: () => of([{itemId: 'note', entityName: 'sinergiaNote', title: 'New note'}])});
  component.notesPopup = [{id: 'editor', record: null}];
  component.createNote({id: 'editor', value: {title: 'New note', description: 'Body'}});
  assert.equal(component.notesPopup.length, 1);
  created.next(true);
  assert.equal(component.notesPopup.length, 0);
  assert.equal(component.notesAttachsList[0].entityJcrName, 'sinergiaNote');
  assert.equal(component.notesAttachsList[0].icon, 'format_align_left');
});