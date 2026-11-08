import {async, ComponentFixture, TestBed} from '@angular/core/testing';

import {SinergiaStructureFormComponent} from './sinergia-structure-form.component';

describe('SinergiaStructureFormComponent', () => {
  let component: SinergiaStructureFormComponent;
  let fixture: ComponentFixture<SinergiaStructureFormComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaStructureFormComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaStructureFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
