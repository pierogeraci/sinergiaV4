import {ComponentFixture, TestBed} from '@angular/core/testing';

import {ZoonStructureComponent} from './zoon-structure.component';

describe('ZoonStructureComponent', () => {
  let component: ZoonStructureComponent;
  let fixture: ComponentFixture<ZoonStructureComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonStructureComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonStructureComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
