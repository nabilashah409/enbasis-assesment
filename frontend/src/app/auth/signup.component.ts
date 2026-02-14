import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from './auth.service';
import { getApiErrorMessage } from '../shared/utils/api.util';

@Component({
  selector: 'app-signup',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './signup.component.html',
  styleUrls: ['./login.component.css'],
})
export class SignupComponent {
  username = '';
  password = '';
  confirmPassword = '';
  loading = false;
  error = '';

  constructor(private auth: AuthService) {}

  onSubmit() {
    this.error = '';
    const u = this.username.trim();
    if (!u || u.length < 2) {
      this.error = 'Username must be at least 2 characters';
      return;
    }
    if (!this.password || this.password.length < 6) {
      this.error = 'Password must be at least 6 characters';
      return;
    }
    if (this.password !== this.confirmPassword) {
      this.error = 'Passwords do not match';
      return;
    }
    this.loading = true;
    this.auth.register(u, this.password).subscribe({
      next: (res) => {
        this.loading = false;
        if (!res) this.error = 'Registration failed';
      },
      error: (err) => {
        this.loading = false;
        this.error = getApiErrorMessage(err, 'Registration failed');
      },
    });
  }
}
