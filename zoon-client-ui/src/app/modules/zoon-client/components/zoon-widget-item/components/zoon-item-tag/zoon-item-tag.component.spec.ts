import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonItemTagComponent } from './zoon-item-tag.component';

describe('ZoonItemTagComponent', () => {
  let component: ZoonItemTagComponent;
  let fixture: ComponentFixture<ZoonItemTagComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonItemTagComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonItemTagComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
