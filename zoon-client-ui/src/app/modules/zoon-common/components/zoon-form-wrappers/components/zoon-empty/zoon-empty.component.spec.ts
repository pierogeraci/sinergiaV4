import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonEmptyComponent } from './zoon-empty.component';

describe('ZoonEmptyComponent', () => {
  let component: ZoonEmptyComponent;
  let fixture: ComponentFixture<ZoonEmptyComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonEmptyComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonEmptyComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
