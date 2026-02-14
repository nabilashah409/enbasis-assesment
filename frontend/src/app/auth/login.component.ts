import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from './auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css'],
})
export class LoginComponent {
  username = '';
  password = '';
  loading = false;
  error = '';

  constructor(private auth: AuthService) {}

  onSubmit() {
    this.error = '';
    if (!this.username.trim() || !this.password) {
      this.error = 'Enter username and password';
      return;
    }
    this.loading = true;
    this.auth.login(this.username, this.password).subscribe({
      next: (res) => {
        this.loading = false;
        if (!res) this.error = 'Invalid username or password';
      },
      error: () => {
        this.loading = false;
        this.error = 'Invalid username or password';
      },
    });
  }
}
