import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaItemInfoAssetComponent } from './sinergia-item-info-asset.component';

describe('SinergiaItemInfoAssetComponent', () => {
  let component: SinergiaItemInfoAssetComponent;
  let fixture: ComponentFixture<SinergiaItemInfoAssetComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaItemInfoAssetComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaItemInfoAssetComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
