import { ComponentFixture, TestBed } from '@angular/core/testing';
import {WidgetJobFormComponent} from './widget-job-form.component';


describe('WidgetJobFormComponent', () => {
  let component: WidgetJobFormComponent;
  let fixture: ComponentFixture<WidgetJobFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetJobFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetJobFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
