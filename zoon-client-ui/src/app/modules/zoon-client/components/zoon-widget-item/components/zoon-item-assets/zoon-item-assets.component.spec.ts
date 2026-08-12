import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonItemAssetsComponent } from './zoon-item-assets.component';

describe('ZoonItemAssetsComponent', () => {
  let component: ZoonItemAssetsComponent;
  let fixture: ComponentFixture<ZoonItemAssetsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonItemAssetsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonItemAssetsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
