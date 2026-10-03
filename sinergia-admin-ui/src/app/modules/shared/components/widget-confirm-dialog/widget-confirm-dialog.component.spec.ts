import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetConfirmDialogComponent } from './widget-confirm-dialog.component';

describe('WidgetConfirmDialogComponent', () => {
  let component: WidgetConfirmDialogComponent;
  let fixture: ComponentFixture<WidgetConfirmDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetConfirmDialogComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetConfirmDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
