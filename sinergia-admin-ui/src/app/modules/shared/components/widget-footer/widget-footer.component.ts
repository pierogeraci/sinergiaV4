import { Component, Input } from '@angular/core';
import { TranslateModule } from '@ngx-translate/core';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-widget-footer',
  standalone: true,
  templateUrl: './widget-footer.component.html',
  styleUrl: './widget-footer.component.scss',
  imports: [TranslateModule, MatIconModule]
})
export class WidgetFooterComponent {
  @Input() fixed = true;
}
