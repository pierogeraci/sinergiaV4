import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {ZoonWidgetConfirmDialogComponent} from './zoon-widget-confirm-dialog.component';

describe('ZoonWidgetConfirmDialogComponent', () => {
  let component: ZoonWidgetConfirmDialogComponent;
  let fixture: ComponentFixture<ZoonWidgetConfirmDialogComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetConfirmDialogComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetConfirmDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
