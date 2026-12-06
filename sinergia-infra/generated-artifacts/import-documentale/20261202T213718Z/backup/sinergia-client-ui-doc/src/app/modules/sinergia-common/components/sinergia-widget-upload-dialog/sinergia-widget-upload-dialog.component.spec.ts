import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetUploadDialogComponent } from './sinergia-widget-upload-dialog.component';

describe('SinergiaWidgetUploadDialogComponent', () => {
  let component: SinergiaWidgetUploadDialogComponent;
  let fixture: ComponentFixture<SinergiaWidgetUploadDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetUploadDialogComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetUploadDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
