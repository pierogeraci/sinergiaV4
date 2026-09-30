import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonFormComponent } from './zoon-form.component';

describe('ZoonFormComponent', () => {
  let component: ZoonFormComponent;
  let fixture: ComponentFixture<ZoonFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonFormComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
