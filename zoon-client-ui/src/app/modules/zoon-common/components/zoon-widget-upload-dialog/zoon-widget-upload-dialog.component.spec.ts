import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetUploadDialogComponent } from './zoon-widget-upload-dialog.component';

describe('ZoonWidgetUploadDialogComponent', () => {
  let component: ZoonWidgetUploadDialogComponent;
  let fixture: ComponentFixture<ZoonWidgetUploadDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetUploadDialogComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetUploadDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
