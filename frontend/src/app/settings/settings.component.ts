import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { UserService, UserProfile } from '../users/user.service';
import { getApiErrorMessage } from '../shared/utils/api.util';

const STORAGE_THEME = 'app.theme';
const STORAGE_EMAIL_ALERTS = 'app.notifications.emailAlerts';
const STORAGE_RESTOCK_ALERTS = 'app.notifications.restockAlerts';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './settings.component.html',
})
export class SettingsComponent implements OnInit {
  profile: UserProfile | null = null;
  email = '';
  loading = false;
  error = '';
  saveSuccess = false;

  currentPassword = '';
  newPassword = '';
  confirmPassword = '';
  passwordChanging = false;
  passwordError = '';
  passwordSuccess = false;

  theme: 'light' | 'dark' = 'light';
  emailAlerts = true;
  restockAlerts = true;

  readonly themeOptions = [
    { value: 'light', label: 'Light' },
    { value: 'dark', label: 'Dark' },
  ];

  constructor(private userService: UserService) {}

  ngOnInit(): void {
    this.loadProfile();
    this.theme = (localStorage.getItem(STORAGE_THEME) as 'light' | 'dark') || 'light';
    this.emailAlerts = localStorage.getItem(STORAGE_EMAIL_ALERTS) !== 'false';
    this.restockAlerts = localStorage.getItem(STORAGE_RESTOCK_ALERTS) !== 'false';
    this.applyTheme();
  }

  private applyTheme(): void {
    document.documentElement.setAttribute('data-theme', this.theme);
  }

  loadProfile(): void {
    this.loading = true;
    this.error = '';
    this.userService.getProfile().subscribe({
      next: (p) => {
        this.profile = p;
        this.email = p.email ?? '';
        this.loading = false;
      },
      error: (e) => {
        this.error = getApiErrorMessage(e, 'Failed to load profile');
        this.loading = false;
      },
    });
  }

  saveEmail(): void {
    this.error = '';
    this.saveSuccess = false;
    this.userService.updateProfile(this.email).subscribe({
      next: (p) => {
        this.profile = p;
        this.email = p.email ?? '';
        this.saveSuccess = true;
      },
      error: (e) => (this.error = getApiErrorMessage(e, 'Failed to save')),
    });
  }

  changePassword(): void {
    this.passwordError = '';
    this.passwordSuccess = false;
    if (this.newPassword !== this.confirmPassword) {
      this.passwordError = 'New password and confirmation do not match';
      return;
    }
    if (this.newPassword.length < 6) {
      this.passwordError = 'New password must be at least 6 characters';
      return;
    }
    this.passwordChanging = true;
    this.userService.changePassword(this.currentPassword, this.newPassword).subscribe({
      next: () => {
        this.currentPassword = this.newPassword = this.confirmPassword = '';
        this.passwordSuccess = true;
        this.passwordChanging = false;
      },
      error: (e) => {
        this.passwordError = getApiErrorMessage(e, 'Failed to change password');
        this.passwordChanging = false;
      },
    });
  }

  setTheme(value: 'light' | 'dark'): void {
    this.theme = value;
    localStorage.setItem(STORAGE_THEME, value);
    this.applyTheme();
  }

  setEmailAlerts(value: boolean): void {
    this.emailAlerts = value;
    localStorage.setItem(STORAGE_EMAIL_ALERTS, String(value));
  }

  setRestockAlerts(value: boolean): void {
    this.restockAlerts = value;
    localStorage.setItem(STORAGE_RESTOCK_ALERTS, String(value));
  }
}
