import {async, ComponentFixture, TestBed} from '@angular/core/testing';

import {ZoonStructureFormComponent} from './zoon-structure-form.component';

describe('ZoonStructureFormComponent', () => {
  let component: ZoonStructureFormComponent;
  let fixture: ComponentFixture<ZoonStructureFormComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonStructureFormComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonStructureFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
