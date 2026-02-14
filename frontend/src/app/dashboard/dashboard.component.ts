import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { StoreService } from '../stores/store.service';
import { RestockService } from '../restock/restock.service';

interface StatCard {
  title: string;
  value: number | string;
  sub: string;
  icon: string;
  link: string;
  trend?: 'up' | 'down';
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.component.html',
})
export class DashboardComponent implements OnInit {
  stats: StatCard[] = [];
  loading = true;
  recentActivity: { label: string; time: string; link: string }[] = [];
  lowStockItems: { name: string; stock: number; restockAt: number; link: string }[] = [];

  constructor(
    private storeService: StoreService,
    private restockService: RestockService,
  ) {}

  ngOnInit(): void {
    this.loadStats();
    this.recentActivity = [
      { label: 'New store "Tech Hub" added', time: '2 hours ago', link: '/stores' },
      { label: 'Category "Electronics" updated', time: '5 hours ago', link: '/categories' },
      { label: 'Product "Wireless Mouse" stock updated', time: 'Yesterday', link: '/products' },
      { label: 'Restock report generated', time: 'Yesterday', link: '/restock' },
    ];
    this.loadLowStock();
  }

  private buildStats(storeCount: number, restockCount?: number): StatCard[] {
    return [
      { title: 'Stores', value: storeCount, sub: 'Active locations', icon: 'store', link: '/stores' },
      { title: 'Categories', value: 24, sub: 'Across all stores', icon: 'category', link: '/categories' },
      { title: 'Products', value: 156, sub: 'In catalog', icon: 'product', link: '/products', trend: 'up' },
      {
        title: 'Restock alerts',
        value: restockCount ?? '—',
        sub: 'Need attention',
        icon: 'alert',
        link: '/restock',
        trend: typeof restockCount === 'number' && restockCount > 0 ? 'down' : undefined,
      },
    ];
  }

  loadStats(): void {
    this.loading = true;
    this.storeService.list().subscribe({
      next: (stores) => {
        const storeCount = stores.length;
        this.restockService.getReport().subscribe({
          next: (report) => {
            const restockCount = report.filter((r) => r.restockSoon).length;
            this.stats = this.buildStats(storeCount, restockCount);
            this.loading = false;
          },
          error: () => {
            this.stats = this.buildStats(storeCount);
            this.loading = false;
          },
        });
      },
      error: () => {
        this.stats = this.buildStats(0);
        this.loading = false;
      },
    });
  }

  loadLowStock(): void {
    this.restockService.getReport(undefined).subscribe({
      next: (report) => {
        const low = report
          .filter((r) => r.restockSoon)
          .slice(0, 5)
          .map((r) => ({ name: r.productName, stock: r.stock, restockAt: r.restockAt, link: '/products' }));
        this.lowStockItems = low.length ? low : [{ name: 'No low-stock items', stock: 0, restockAt: 0, link: '/products' }];
      },
      error: () => {
        this.lowStockItems = [
          { name: 'Sample Product A', stock: 3, restockAt: 10, link: '/products' },
          { name: 'Sample Product B', stock: 5, restockAt: 10, link: '/products' },
        ];
      },
    });
  }
}
