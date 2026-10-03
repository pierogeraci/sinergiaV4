import {Component, Inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

import {HttpRuleService} from '../../services/http-rule.service';
import {IRuleTestDialogData, IRuleTestResponse} from '../../models/interface';

@Component({
  selector: 'app-widget-rule-test-dialog',
  standalone: false,
  templateUrl: './widget-rule-test-dialog.component.html',
  styleUrl: './widget-rule-test-dialog.component.scss'
})
export class WidgetRuleTestDialogComponent {
  parametersJson = '{}';
  isLoading = false;
  inputError = '';
  testError = '';
  testErrorType = '';
  resultText = '';
  hasResult = false;

  constructor(
    private readonly dialogRef: MatDialogRef<WidgetRuleTestDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public readonly data: IRuleTestDialogData,
    private readonly httpRuleService: HttpRuleService
  ) {}

  runTest(): void {
    this.inputError = '';
    this.testError = '';
    this.testErrorType = '';
    this.resultText = '';
    this.hasResult = false;

    let parameters: unknown;
    try {
      parameters = JSON.parse(this.parametersJson);
    } catch {
      this.inputError = 'dialog.rule-test.invalid-json';
      return;
    }

    if (!this.isParameterObject(parameters)) {
      this.inputError = 'dialog.rule-test.parameters-object-required';
      return;
    }

    this.isLoading = true;
    this.httpRuleService.executeRuleTest({
      name: this.data.name.trim(),
      code: this.data.code,
      parameters
    }).subscribe({
      next: (response: IRuleTestResponse) => {
        this.isLoading = false;
        if (response.success) {
          this.hasResult = true;
          this.resultText = this.formatResult(response.result);
        } else {
          this.testErrorType = response.errorType || 'RUNTIME_ERROR';
          this.testError = response.message || 'dialog.rule-test.unknown-error';
        }
      },
      error: (error: any) => {
        this.isLoading = false;
        this.testErrorType = 'HTTP_ERROR';
        this.testError = this.httpErrorMessage(error);
      }
    });
  }

  close(): void {
    this.dialogRef.close();
  }

  private isParameterObject(value: unknown): value is { [key: string]: unknown } {
    return value !== null && typeof value === 'object' && !Array.isArray(value);
  }

  private formatResult(result: unknown): string {
    if (result === undefined) {
      return 'undefined';
    }
    if (typeof result === 'string') {
      return result;
    }
    try {
      const formatted = JSON.stringify(result, null, 2);
      return formatted === undefined ? String(result) : formatted;
    } catch {
      return String(result);
    }
  }

  private httpErrorMessage(error: any): string {
    const body = error?.error;
    if (typeof body === 'string' && body.trim()) {
      return body;
    }
    return body?.message || body?.errorCode || error?.message || 'INTERNAL_SERVER_ERROR';
  }
}