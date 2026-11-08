import {of} from 'rxjs';

import {WidgetRuleTestDialogComponent} from './widget-rule-test-dialog.component';

describe('WidgetRuleTestDialogComponent', () => {
  function createComponent() {
    const dialogRef = {close: jasmine.createSpy('close')};
    const ruleService = jasmine.createSpyObj('HttpRuleService', ['executeRuleTest']);
    const component = new WidgetRuleTestDialogComponent(
      dialogRef as any,
      {name: 'EchoRule', code: 'current code'} as any,
      ruleService
    );
    return {component, dialogRef, ruleService};
  }

  it('rejects malformed JSON without calling the backend', () => {
    const {component, ruleService} = createComponent();
    component.parametersJson = '{"name":';

    component.runTest();

    expect(component.inputError).toBe('dialog.rule-test.invalid-json');
    expect(ruleService.executeRuleTest).not.toHaveBeenCalled();
  });

  it('sends an object and formats a successful result', () => {
    const {component, ruleService} = createComponent();
    component.parametersJson = '{"name":"Mario","amount":10}';
    ruleService.executeRuleTest.and.returnValue(of({
      success: true,
      result: {valid: true, count: 2}
    }));

    component.runTest();

    expect(ruleService.executeRuleTest).toHaveBeenCalledWith({
      name: 'EchoRule',
      code: 'current code',
      parameters: {name: 'Mario', amount: 10}
    });
    expect(component.resultText).toContain('"valid": true');
    expect(component.testError).toBe('');
  });

  it('shows the error returned by the rule without changing the input', () => {
    const {component, ruleService} = createComponent();
    component.parametersJson = '{"name":"Mario"}';
    ruleService.executeRuleTest.and.returnValue(of({
      success: false,
      result: null,
      errorType: 'COMPILATION_ERROR',
      message: 'classe non compilabile'
    }));

    component.runTest();

    expect(component.testErrorType).toBe('COMPILATION_ERROR');
    expect(component.testError).toBe('classe non compilabile');
    expect(component.parametersJson).toBe('{"name":"Mario"}');
  });

  it('keeps an empty successful result visible', () => {
    const {component, ruleService} = createComponent();
    ruleService.executeRuleTest.and.returnValue(of({
      success: true,
      result: ''
    }));

    component.runTest();

    expect(component.hasResult).toBeTrue();
    expect(component.resultText).toBe('');
  });

  it('rejects a JSON array because Janino receives a parameter map', () => {
    const {component, ruleService} = createComponent();
    component.parametersJson = '["not", "an", "object"]';

    component.runTest();

    expect(component.inputError).toBe('dialog.rule-test.parameters-object-required');
    expect(ruleService.executeRuleTest).not.toHaveBeenCalled();
  });
});