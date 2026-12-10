import { Component, inject, OnInit } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-signup-form',
  templateUrl: './signup-form.html',
  styleUrl: './signup-form.scss',
})
export class SignupForm implements OnInit {
  private readonly authService = inject(AuthService);

  ngOnInit(): void {
    this.authService.register();
  }
}
