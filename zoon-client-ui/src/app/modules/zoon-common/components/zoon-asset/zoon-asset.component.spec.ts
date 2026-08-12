import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonAssetComponent } from './zoon-asset.component';

describe('ZoonAssetComponent', () => {
  let component: ZoonAssetComponent;
  let fixture: ComponentFixture<ZoonAssetComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonAssetComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonAssetComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
