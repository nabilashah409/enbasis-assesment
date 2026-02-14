import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { StoreService, Store } from './store.service';
import { PageCardComponent } from '../shared/components/page-card/page-card.component';
import { DataTableComponent } from '../shared/components/data-table/data-table.component';
import { DialogComponent } from '../shared/components/dialog/dialog.component';
import type { DataColumn, TableActionButton } from '../shared/models/data-table.model';
import { getApiErrorMessage } from '../shared/utils/api.util';

@Component({
  selector: 'app-stores',
  standalone: true,
  imports: [CommonModule, FormsModule, PageCardComponent, DataTableComponent, DialogComponent],
  templateUrl: './stores.component.html',
})
export class StoresComponent implements OnInit {
  stores: Store[] = [];
  loading = false;
  error = '';
  dialogOpen = false;
  editingStore: Store | null = null;
  formName = '';
  formSlug = '';

  tableColumns: DataColumn[] = [
    { key: 'name', label: 'Name' },
    { key: 'slug', label: 'Slug' },
  ];

  tableActions: TableActionButton[] = [
    { id: 'edit', label: 'Edit', class: 'secondary' },
    { id: 'delete', label: 'Delete', class: 'danger' },
  ];

  constructor(private storeService: StoreService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.storeService.list().subscribe({
      next: (list) => { this.stores = list; this.loading = false; },
      error: (e) => { this.error = getApiErrorMessage(e, 'Failed to load'); this.loading = false; },
    });
  }

  openDialog(store: Store | null): void {
    this.editingStore = store;
    this.formName = store ? store.name : '';
    this.formSlug = store ? store.slug : '';
    this.dialogOpen = true;
  }

  submitDialog(): void {
    if (!this.formName.trim() || !this.formSlug.trim()) {
      this.error = 'Name and slug are required';
      return;
    }
    this.error = '';
    if (this.editingStore) {
      this.storeService.update(this.editingStore.id, { name: this.formName.trim(), slug: this.formSlug.trim() }).subscribe({
        next: () => { this.dialogOpen = false; this.load(); },
        error: (e) => this.error = getApiErrorMessage(e, 'Update failed'),
      });
    } else {
      this.storeService.create({ name: this.formName.trim(), slug: this.formSlug.trim() }).subscribe({
        next: () => { this.dialogOpen = false; this.load(); },
        error: (e) => this.error = getApiErrorMessage(e, 'Create failed'),
      });
    }
  }

  onTableAction(event: { actionId: string; row: Store }): void {
    if (event.actionId === 'edit') {
      this.openDialog(event.row);
    } else if (event.actionId === 'delete') {
      if (!confirm('Delete this store?')) return;
      this.storeService.delete(event.row.id).subscribe({
        next: () => this.load(),
        error: (e) => this.error = getApiErrorMessage(e, 'Delete failed'),
      });
    }
  }
}
