import { Component, HostListener, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { RestockService, RestockReportItem } from '../restock/restock.service';
import { getApiErrorMessage } from '../shared/utils/api.util';

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './layout.component.html',
  styleUrls: ['./layout.component.css'],
})
export class LayoutComponent implements OnDestroy {
  profileOpen = false;
  notificationsOpen = false;
  lowStockAlerts: RestockReportItem[] = [];
  lowStockLoading = false;
  refreshPricesLoading = false;
  refreshPricesError = '';
  updateStockLoading = false;
  updateStockError = '';
  updateStockMessage = '';

  constructor(
    public auth: AuthService,
    private restockService: RestockService,
  ) {}

  getInitials(): string {
    const name = this.auth.getUsername();
    if (!name) return '?';
    const parts = name.trim().split(/\s+/);
    if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
    return name.slice(0, 2).toUpperCase();
  }

  toggleProfile(): void {
    this.profileOpen = !this.profileOpen;
    if (this.profileOpen) this.notificationsOpen = false;
    this.refreshPricesError = '';
    this.updateStockError = '';
    this.updateStockMessage = '';
  }

  closeProfile(): void {
    this.profileOpen = false;
  }

  toggleNotifications(): void {
    this.notificationsOpen = !this.notificationsOpen;
    if (this.notificationsOpen) {
      this.profileOpen = false;
      this.loadLowStockAlerts();
    }
  }

  closeNotifications(): void {
    this.notificationsOpen = false;
  }

  loadLowStockAlerts(): void {
    this.lowStockLoading = true;
    this.lowStockAlerts = [];
    this.restockService.getReport(undefined).subscribe({
      next: (list) => {
        this.lowStockAlerts = list.filter((r) => r.restockSoon);
        this.lowStockLoading = false;
      },
      error: () => {
        this.lowStockLoading = false;
      },
    });
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: Event): void {
    const target = event.target as HTMLElement;
    if (this.profileOpen && !target.closest('.app-header__profile-wrap')) {
      this.closeProfile();
    }
    if (this.notificationsOpen && !target.closest('.app-header__notifications-wrap')) {
      this.closeNotifications();
    }
  }

  runRefreshPrices(): void {
    this.refreshPricesLoading = true;
    this.refreshPricesError = '';
    this.restockService.refreshPrices().subscribe({
      next: () => {
        this.refreshPricesLoading = false;
      },
      error: (e) => {
        this.refreshPricesError = getApiErrorMessage(e, 'Refresh failed');
        this.refreshPricesLoading = false;
      },
    });
  }

  private snackbarTimeout: ReturnType<typeof setTimeout> | null = null;

  runUpdateStock(): void {
    this.updateStockLoading = true;
    this.updateStockError = '';
    this.updateStockMessage = '';
    this.clearSnackbarTimeout();
    this.restockService.simulateSales().subscribe({
      next: (res) => {
        this.updateStockLoading = false;
        if (res.updated === 0) {
          this.updateStockMessage = 'No products with stock to reduce.';
        } else {
          this.updateStockMessage = `Reduced stock on ${res.updated} product(s). Check Restock Report.`;
        }
        this.scheduleSnackbarDismiss();
      },
      error: (e) => {
        this.updateStockError = getApiErrorMessage(e, 'Update stock failed');
        this.updateStockLoading = false;
      },
    });
  }

  private scheduleSnackbarDismiss(): void {
    this.clearSnackbarTimeout();
    this.snackbarTimeout = setTimeout(() => this.dismissSnackbar(), 6000);
  }

  private clearSnackbarTimeout(): void {
    if (this.snackbarTimeout) {
      clearTimeout(this.snackbarTimeout);
      this.snackbarTimeout = null;
    }
  }

  dismissSnackbar(): void {
    this.clearSnackbarTimeout();
    this.updateStockMessage = '';
  }

  ngOnDestroy(): void {
    this.clearSnackbarTimeout();
  }

  signOut(): void {
    this.closeProfile();
    this.auth.logout();
  }
}
