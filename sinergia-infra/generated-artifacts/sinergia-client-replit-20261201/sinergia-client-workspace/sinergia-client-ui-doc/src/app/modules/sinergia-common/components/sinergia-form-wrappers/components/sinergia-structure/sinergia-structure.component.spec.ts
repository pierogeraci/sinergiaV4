import {ComponentFixture, TestBed} from '@angular/core/testing';

import {SinergiaStructureComponent} from './sinergia-structure.component';

describe('SinergiaStructureComponent', () => {
  let component: SinergiaStructureComponent;
  let fixture: ComponentFixture<SinergiaStructureComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaStructureComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaStructureComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
