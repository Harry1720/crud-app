import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { FeedbackOverlay } from './core/layout/feedback-overlay/feedback-overlay';
@Component({
  imports: [RouterOutlet, FeedbackOverlay],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('crud-app');
}
