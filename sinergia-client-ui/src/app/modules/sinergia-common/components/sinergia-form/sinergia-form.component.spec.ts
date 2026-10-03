import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaFormComponent } from './sinergia-form.component';

describe('SinergiaFormComponent', () => {
  let component: SinergiaFormComponent;
  let fixture: ComponentFixture<SinergiaFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaFormComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
