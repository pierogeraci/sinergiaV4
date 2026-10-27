import '@angular/compiler';
import * as angular from '@angular/core';
import * as dialog from '@angular/material/dialog';
import * as http from '@angular/common/http';
import {createRequire} from 'node:module';
import {readFileSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
import {dirname, resolve} from 'node:path';
import vm from 'node:vm';
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {of, throwError, Subject} from 'rxjs';
import {TestScheduler} from 'rxjs/testing';

const require = createRequire(import.meta.url);
const ts = require('typescript');
const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const directory = 'src/app/modules/sinergia-client/components/sinergia-widget-item';
function load(path) {
  const {outputText} = ts.transpileModule(readFileSync(resolve(root, path), 'utf8'), {
    compilerOptions: {target: ts.ScriptTarget.ES2020, module: ts.ModuleKind.CommonJS,
      experimentalDecorators: true, emitDecoratorMetadata: false}
  });
  const exports = {};
  vm.runInNewContext(outputText, {exports, atob, console, require: name => {
    if (name === '@angular/core') return angular;
    if (name === '@angular/material/dialog') return dialog;
    if (name === '@angular/common/http') return http;
    if (name.endsWith('/config/config')) return {
      FAIL_ERROR_UNAUTHORIZED_GET_ITEM: {it: 'Formato non supportato', en: 'Unsupported format'}
    };
    if (name.startsWith('.')) return {};
    return require(name);
  }});
  return exports;
}
const {SinergiaItemWorkflowChartComponent: Chart} = load(
  `${directory}/components/sinergia-item-workflow-chart/sinergia-item-workflow-chart.component.ts`);
const {SinergiaWidgetItemHttpService: Service} = load(
  `${directory}/services/sinergia-widget-item-http.service.ts`);
const {workflowStateRefresh} = load(`${directory}/services/workflow-state-refresh.ts`);
const b64 = value => Buffer.from(value).toString('base64');
const svg = '<svg xmlns="http://www.w3.org/2000/svg"><text>In lavorazione</text></svg>';
function chart(response) {
  const calls = [];
  const component = new Chart({}, {itemId: 'item', collectionName: 'protocolInstances'}, {
    getItemWorkflow: (...args) => {calls.push(args); return response;}
  }, {getCurrentLanguage: () => 'it'});
  return {component, calls};
}
test('workflow request sends the two headers required by the controller', () => {
  let options;
  const service = new Service({
    get: (url, value) => {options = value; return of({data: 'image'});}
  }, {getItemWorkflow: () => '/workflow/'}, {}, {}, {});
  service.getItemWorkflow('item', 'protocolInstances').subscribe();
  assert.equal(options.headers.get('itemId'), 'item');
  assert.equal(options.headers.get('collectionName'), 'protocolInstances');
  assert.equal(options.headers.has('itemJCRUUID'), false);
});
test('dialog propagates item identity and renders single/double base64 SVG', () => {
  for (const encoded of [b64(svg), b64(b64(svg))]) {
    const {component, calls} = chart(of(encoded));
    assert.deepEqual(calls[0], ['item', 'protocolInstances']);
    assert.equal(component.urlWorkflow, `data:image/svg+xml;base64,${b64(svg)}`);
    assert.equal(component.isLoading, false);
  }
});
test('HTTP errors without multilingual payload never throw a secondary JS exception', () => {
  for (const error of [{error: ''}, {error: {message: 'Bad Request'}}, {}]) {
    const {component} = chart(throwError(() => error));
    assert.equal(component.errorMessage, 'sinergia-item-workflow-chart.load-error');
    assert.equal(component.isLoading, false);
  }
});
test('invalid images are rejected and closing unsubscribes from pending requests', () => {
  assert.equal(chart(of('invalid-base64!')).component.urlWorkflow, '');
  const response = new Subject();
  const {component} = chart(response);
  component.ngOnDestroy();
  assert.equal(response.observed, false);
});
test('an open chart refreshes without flicker or overlapping requests and stops on close', () => {
  const scheduler = new TestScheduler(() => {});
  scheduler.run(() => {
    const pending = new Subject();
    let calls = 0;
    const component = new Chart({}, {itemId: 'owned', collectionName: 'ownedInstances'}, {
      getItemWorkflow: () => ++calls === 1 ? pending : of(b64(svg.replace('In lavorazione', 'Concluso')))
    }, {getCurrentLanguage: () => 'it'});
    component.ngOnInit();
    scheduler.schedule(() => {
      assert.equal(calls, 1);
      pending.next(b64(svg));
      pending.complete();
      assert.equal(component.isLoading, false);
    }, 6000);
    scheduler.schedule(() => {
      assert.equal(calls, 2);
      assert.match(atob(component.urlWorkflow.split(',')[1]), /Concluso/);
      assert.equal(component.isLoading, false);
      component.ngOnDestroy();
    }, 10001);
    scheduler.schedule(() => assert.equal(calls, 2), 16000);
  });
});
test('an interrupted response cannot leave the workflow popup loading indefinitely', () => {
  const scheduler = new TestScheduler((actual, expected) => assert.deepEqual(actual, expected));
  scheduler.run(({cold, flush}) => {
    const service = new Service({get: () => cold('-')},
      {getItemWorkflow: () => '/workflow/'}, {}, {}, {});
    let error;
    service.getItemWorkflow('item', 'protocolInstances').subscribe({error: value => error = value});
    flush();
    assert.equal(error.name, 'TimeoutError');
  });
});

function snapshot(state = 'timer') {
  return {data: {workflow: [{state}], titolo: 'unsaved'},
    workflowInstanceId: 73, workflowTaskId: -2, workflowStateMultilingualLabel: {it: state}};
}

test('automatic refresh changes only workflow metadata, preserving unsaved fields', () => {
  const scheduler = new TestScheduler(() => {});
  scheduler.run(() => {
    const details = snapshot();
    const target = {id: 'owned', entityName: 'ownedEntity', details};
    const response = snapshot('signal');
    response.data.titolo = 'persisted';
    const subscription = workflowStateRefresh(() => target, () => of(response),
      () => assert.fail('unexpected error'), 5).subscribe();
    scheduler.schedule(() => {
      assert.equal(details.data.workflow[0].state, 'signal');
      assert.equal(details.workflowStateMultilingualLabel.it, 'signal');
      assert.equal(details.data.titolo, 'unsaved');
      subscription.unsubscribe();
    }, 6);
  });
});

test('workflow refresh rejects late responses and never overlaps requests', () => {
  const scheduler = new TestScheduler(() => {});
  scheduler.run(() => {
    let target = {id: 'one', entityName: 'entity', details: snapshot()};
    const old = target.details;
    const pending = new Subject();
    let calls = 0;
    const subscription = workflowStateRefresh(() => target, () => {calls++; return pending;},
      () => assert.fail('unexpected error'), 5).subscribe();
    scheduler.schedule(() => {
      assert.equal(calls, 1);
      target = {id: 'two', entityName: 'entity', details: snapshot('other')};
      pending.next(snapshot('signal'));
      assert.equal(old.data.workflow[0].state, 'timer');
      assert.equal(target.details.data.workflow[0].state, 'other');
      subscription.unsubscribe();
      assert.equal(pending.observed, false);
    }, 16);
  });
});

test('workflow refresh skips loading targets and retries a failed read', () => {
  const scheduler = new TestScheduler(() => {});
  scheduler.run(() => {
    const target = {id: 'owned', entityName: 'entity', details: snapshot()};
    let ready = false, calls = 0, errors = 0;
    const subscription = workflowStateRefresh(() => ready ? target : null,
      () => ++calls === 1 ? throwError(() => new Error('unavailable')) : of(snapshot('completed')),
      () => errors++, 5).subscribe();
    scheduler.schedule(() => ready = true, 6);
    scheduler.schedule(() => {
      assert.equal(errors, 1);
      assert.equal(calls, 2);
      assert.equal(target.details.data.workflow[0].state, 'completed');
      assert.equal(target.details.data.titolo, 'unsaved');
      subscription.unsubscribe();
    }, 16);
  });
});

test('workflow refresh discards old details after an action on the same item', () => {
  const scheduler = new TestScheduler(() => {});
  scheduler.run(() => {
    const target = {id: 'owned', entityName: 'entity', details: snapshot()};
    const pending = new Subject();
    const subscription = workflowStateRefresh(() => target, () => pending,
      () => assert.fail('unexpected error'), 5).subscribe();
    scheduler.schedule(() => {
      target.details = snapshot('newer-action-result');
      pending.next(snapshot('obsolete-read'));
      assert.equal(target.details.data.workflow[0].state, 'newer-action-result');
      subscription.unsubscribe();
    }, 6);
  });
});

test('an interrupted workflow read times out and permits the next refresh', () => {
  const scheduler = new TestScheduler(() => {});
  scheduler.run(() => {
    const target = {id: 'owned', entityName: 'entity', details: snapshot()};
    const stalled = new Subject();
    let calls = 0, errors = 0;
    const subscription = workflowStateRefresh(() => target,
      () => ++calls === 1 ? stalled : of(snapshot('recovered')), () => errors++, 5000).subscribe();
    scheduler.schedule(() => {
      assert.equal(errors, 1);
      assert.equal(stalled.observed, false);
      assert.equal(calls, 2);
      assert.equal(target.details.data.workflow[0].state, 'recovered');
      subscription.unsubscribe();
    }, 25001);
  });
});
