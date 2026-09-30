import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonSelectComponent } from './zoon-select.component';

describe('ZoonSelectComponent', () => {
  let component: ZoonSelectComponent;
  let fixture: ComponentFixture<ZoonSelectComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonSelectComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonSelectComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
