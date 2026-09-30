import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonAvailableTimesListComponent as AvailableTimesListComponent } from './zoon-available-times-list.component';

describe('AvailableTimesListComponent', () => {
  let component: AvailableTimesListComponent;
  let fixture: ComponentFixture<AvailableTimesListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ AvailableTimesListComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(AvailableTimesListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
