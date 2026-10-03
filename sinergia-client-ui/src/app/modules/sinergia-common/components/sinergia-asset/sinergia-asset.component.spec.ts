import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaAssetComponent } from './sinergia-asset.component';

describe('SinergiaAssetComponent', () => {
  let component: SinergiaAssetComponent;
  let fixture: ComponentFixture<SinergiaAssetComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaAssetComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaAssetComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
