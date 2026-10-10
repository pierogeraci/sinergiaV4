// Real Angular headers and RxJS execution, isolated from the app's implicit spec bootstrap.
import '@angular/compiler';
import * as angular from '@angular/core';
import * as angularHttp from '@angular/common/http';
import {readFileSync} from 'node:fs';
import {createRequire} from 'node:module';
import vm from 'node:vm';
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {firstValueFrom, of, Subject} from 'rxjs';

const require = createRequire(import.meta.url);
const ts = require('typescript');
const source = readFileSync(new URL('../src/app/modules/sinergia-common/components/sinergia-form-wrappers/components/sinergia-lookup/services/sinergia-lookup-http.service.ts',
  import.meta.url), 'utf8');
const {outputText} = ts.transpileModule(source, {
  compilerOptions: {target: ts.ScriptTarget.ES2020, module: ts.ModuleKind.CommonJS,
    experimentalDecorators: true, emitDecoratorMetadata: false}
});
const exports = {};
vm.runInNewContext(outputText, {
  exports, console,
  require: name => {
    if (name === '@angular/core') return angular;
    if (name === '@angular/common/http') return angularHttp;
    if (name.startsWith('.')) return {};
    return require(name);
  }
});
const {SinergiaLookupHttpService} = exports;

function fixture(pages) {
  const requests = [];
  const service = new SinergiaLookupHttpService({
    post: (url, body, options) => {
      requests.push({url, body, options});
      const page = pages.shift();
      assert.ok(page, 'No unexpected continuation request');
      return of({data: page});
    }
  }, {getItemReferenceSearch: () => '/reference/search/'});
  return {service, requests};
}

test('Client propagates limit and filters in the body through the existing service chain', async () => {
  const filters = [{rsqlPF: 'enabled', operator: '==', rsqlSF: true}];
  const {service, requests} = fixture([{items: [{itemId: 'a'}], lastPage: true, searchId: null}]);
  const page = await firstValueFrom(service.getItemReferencePage('Pro', 'source', 'link', 7, filters));
  assert.equal(page.items[0].itemId, 'a');
  assert.equal(page.lastPage, true);
  assert.equal(requests[0].body.limit, 7);
  assert.equal(requests[0].body.filters, filters);
  assert.equal(requests[0].options.headers.get('entityType'), 'source');
  assert.equal(requests[0].options.headers.get('limit'), '7');
});

test('empty and partial budget pages continue until the authorized suggestion limit is filled', async () => {
  const {service, requests} = fixture([
    {items: [], lastPage: false, searchId: 'first'},
    {items: [{itemId: 'a'}], lastPage: false, searchId: 'second'},
    {items: [{itemId: 'b'}, {itemId: 'c'}], lastPage: false, searchId: 'third'}
  ]);
  const items = await firstValueFrom(service.getItemReferenceSearch('', 'source', 'link', 3, []));
  assert.equal(items.map(item => item.itemId).join(','), 'a,b,c');
  assert.equal(requests.length, 3);
  assert.equal(requests[1].body.cursor, 'first');
  assert.equal(requests[2].body.cursor, 'second');
  assert.equal(requests[2].body.limit, 2);
});

test('lastPage stops continuation even below the requested limit', async () => {
  const {service, requests} = fixture([{items: [], lastPage: true, searchId: null}]);
  const items = await firstValueFrom(service.getItemReferenceSearch('', 'source', 'link', 20, []));
  assert.equal(items.length, 0);
  assert.equal(requests.length, 1);
});

test('large limits are clamped and invalid limits fail before sending HTTP', async () => {
  const {service, requests} = fixture([{items: [], lastPage: true, searchId: null}]);
  await firstValueFrom(service.getItemReferenceSearch('', 'source', 'link', 1000000, []));
  assert.equal(requests[0].body.limit, 100);
  for (const limit of [0, -1, 2.5, Infinity, NaN]) {
    await assert.rejects(firstValueFrom(service.getItemReferenceSearch('', 'source', 'link', limit, [])));
  }
  assert.equal(requests.length, 1);
});

test('a missing or repeated nonterminal cursor fails rather than silently losing results', async () => {
  for (const pages of [
    [{items: [], lastPage: false, searchId: null}],
    [{items: [], lastPage: false, searchId: 'same'}, {items: [], lastPage: false, searchId: 'same'}]
  ]) {
    const {service} = fixture(pages);
    await assert.rejects(firstValueFrom(service.getItemReferenceSearch('', 'source', 'link', 20, [])),
      /progressing cursor/);
  }
});

test('separate subscriptions do not share accumulated counts or continuation cursors', async () => {
  const {service} = fixture([
    {items: [{itemId: 'a'}], lastPage: false, searchId: 'next'},
    {items: [{itemId: 'b'}], lastPage: true, searchId: null},
    {items: [{itemId: 'a'}], lastPage: false, searchId: 'next'},
    {items: [{itemId: 'b'}], lastPage: true, searchId: null}
  ]);
  const result = service.getItemReferenceSearch('', 'source', 'link', 2, []);
  assert.equal((await firstValueFrom(result)).length, 2);
  assert.equal((await firstValueFrom(result)).length, 2);
});

test('unsubscribing cancels the pending page and prevents later continuation', () => {
  const pending = new Subject();
  let calls = 0;
  const service = new SinergiaLookupHttpService({post: () => {
    calls++;
    return pending;
  }}, {getItemReferenceSearch: () => '/reference/search/'});
  const subscription = service.getItemReferenceSearch('', 'source', 'link', 2, []).subscribe();
  subscription.unsubscribe();
  pending.next({data: {items: [], lastPage: false, searchId: 'next'}});
  assert.equal(calls, 1);
});
