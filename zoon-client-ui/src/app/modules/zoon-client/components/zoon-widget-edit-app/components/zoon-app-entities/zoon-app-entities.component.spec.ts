import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonAppEntitiesComponent } from './zoon-app-entities.component';

describe('ZoonAppEntitiesComponent', () => {
  let component: ZoonAppEntitiesComponent;
  let fixture: ComponentFixture<ZoonAppEntitiesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonAppEntitiesComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonAppEntitiesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
