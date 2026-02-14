import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RestockService, RestockReportItem } from './restock.service';
import { StoreService, Store } from '../stores/store.service';
import { getApiErrorMessage } from '../shared/utils/api.util';

@Component({
  selector: 'app-restock-report',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './restock-report.component.html',
})
export class RestockReportComponent implements OnInit {
  stores: Store[] = [];
  report: RestockReportItem[] = [];
  selectedStoreId: number | null = null;
  loading = false;
  error = '';

  constructor(
    private restockService: RestockService,
    private storeService: StoreService,
  ) {}

  ngOnInit() {
    this.storeService.list().subscribe({ next: (list) => this.stores = list });
    this.load();
  }

  load() {
    this.loading = true;
    this.error = '';
    this.restockService.getReport(this.selectedStoreId ?? undefined).subscribe({
      next: (list: RestockReportItem[]) => { this.report = list; this.loading = false; },
      error: (e) => { this.error = getApiErrorMessage(e, 'Failed'); this.loading = false; },
    });
  }
}
