import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaAppEntitiesComponent } from './sinergia-app-entities.component';

describe('SinergiaAppEntitiesComponent', () => {
  let component: SinergiaAppEntitiesComponent;
  let fixture: ComponentFixture<SinergiaAppEntitiesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaAppEntitiesComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaAppEntitiesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
