import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonItemDetailsComponent } from './zoon-item-details.component';

describe('ZoonItemDetailsComponent', () => {
  let component: ZoonItemDetailsComponent;
  let fixture: ComponentFixture<ZoonItemDetailsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonItemDetailsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonItemDetailsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
