import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaNewTagComponent } from './sinergia-new-tag.component';

describe('SinergiaNewTagComponent', () => {
  let component: SinergiaNewTagComponent;
  let fixture: ComponentFixture<SinergiaNewTagComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaNewTagComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaNewTagComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
