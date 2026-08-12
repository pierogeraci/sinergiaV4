import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonSearchInputComponent } from './zoon-search-input.component';

describe('ZoonSearchInputComponent', () => {
  let component: ZoonSearchInputComponent;
  let fixture: ComponentFixture<ZoonSearchInputComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonSearchInputComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonSearchInputComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
