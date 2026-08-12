import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonAssetPreviewComponent } from './zoon-asset-preview.component';

describe('ZoonAssetPreviewComponent', () => {
  let component: ZoonAssetPreviewComponent;
  let fixture: ComponentFixture<ZoonAssetPreviewComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonAssetPreviewComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonAssetPreviewComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
