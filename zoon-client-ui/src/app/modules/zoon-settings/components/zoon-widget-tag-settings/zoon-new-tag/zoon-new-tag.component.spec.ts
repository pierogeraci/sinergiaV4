import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonNewTagComponent } from './zoon-new-tag.component';

describe('ZoonNewTagComponent', () => {
  let component: ZoonNewTagComponent;
  let fixture: ComponentFixture<ZoonNewTagComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonNewTagComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonNewTagComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
