import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonRestoreVersionDialogComponent } from './zoon-restore-version-dialog.component';

describe('ZoonRestoreVersionDialogComponent', () => {
  let component: ZoonRestoreVersionDialogComponent;
  let fixture: ComponentFixture<ZoonRestoreVersionDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonRestoreVersionDialogComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonRestoreVersionDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
