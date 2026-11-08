import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaItemAssetsComponent } from './sinergia-item-assets.component';

describe('SinergiaItemAssetsComponent', () => {
  let component: SinergiaItemAssetsComponent;
  let fixture: ComponentFixture<SinergiaItemAssetsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaItemAssetsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaItemAssetsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
