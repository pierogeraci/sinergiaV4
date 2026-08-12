import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonItemInfoAssetComponent } from './zoon-item-info-asset.component';

describe('ZoonItemInfoAssetComponent', () => {
  let component: ZoonItemInfoAssetComponent;
  let fixture: ComponentFixture<ZoonItemInfoAssetComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonItemInfoAssetComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonItemInfoAssetComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
