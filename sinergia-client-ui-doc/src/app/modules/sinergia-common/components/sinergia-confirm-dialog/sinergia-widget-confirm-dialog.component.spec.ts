import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {SinergiaWidgetConfirmDialogComponent} from './sinergia-widget-confirm-dialog.component';

describe('SinergiaWidgetConfirmDialogComponent', () => {
  let component: SinergiaWidgetConfirmDialogComponent;
  let fixture: ComponentFixture<SinergiaWidgetConfirmDialogComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetConfirmDialogComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetConfirmDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
