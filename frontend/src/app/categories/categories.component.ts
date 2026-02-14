import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CategoryService, Category } from './category.service';
import { StoreService, Store } from '../stores/store.service';
import { PageCardComponent } from '../shared/components/page-card/page-card.component';
import { DataTableComponent } from '../shared/components/data-table/data-table.component';
import { DialogComponent } from '../shared/components/dialog/dialog.component';
import type { DataColumn, TableActionButton } from '../shared/models/data-table.model';
import { getApiErrorMessage } from '../shared/utils/api.util';

@Component({
  selector: 'app-categories',
  standalone: true,
  imports: [CommonModule, FormsModule, PageCardComponent, DataTableComponent, DialogComponent],
  templateUrl: './categories.component.html',
})
export class CategoriesComponent implements OnInit {
  stores: Store[] = [];
  categories: Category[] = [];
  selectedStoreId: number | null = null;
  loading = false;
  error = '';
  dialogOpen = false;
  editingCategory: Category | null = null;
  formName = '';

  tableColumns: DataColumn[] = [
    { key: 'name', label: 'Name' },
  ];

  tableActions: TableActionButton[] = [
    { id: 'edit', label: 'Edit', class: 'secondary' },
    { id: 'delete', label: 'Delete', class: 'danger' },
  ];

  constructor(private categoryService: CategoryService, private storeService: StoreService) {}

  ngOnInit(): void {
    this.storeService.list().subscribe({
      next: (list) => {
        this.stores = list;
        if (list.length && this.selectedStoreId == null) {
          this.selectedStoreId = list[0].id;
          this.onStoreChange();
        }
      },
    });
  }

  onStoreChange(): void {
    this.categories = [];
    this.error = '';
    if (this.selectedStoreId == null) return;
    this.loading = true;
    this.categoryService.listByStore(this.selectedStoreId).subscribe({
      next: (list) => { this.categories = list; this.loading = false; },
      error: (e) => { this.error = getApiErrorMessage(e, 'Failed'); this.loading = false; },
    });
  }

  openDialog(category: Category | null): void {
    this.editingCategory = category;
    this.formName = category ? category.name : '';
    this.dialogOpen = true;
  }

  submitDialog(): void {
    if (!this.formName.trim() || this.selectedStoreId == null) {
      this.error = 'Name is required and a store must be selected';
      return;
    }
    this.error = '';
    const storeId = this.selectedStoreId;
    if (this.editingCategory) {
      this.categoryService.update(this.editingCategory.id, { storeId, name: this.formName.trim() }).subscribe({
        next: () => { this.dialogOpen = false; this.onStoreChange(); },
        error: (e) => this.error = getApiErrorMessage(e, 'Update failed'),
      });
    } else {
      this.categoryService.create({ storeId, name: this.formName.trim() }).subscribe({
        next: () => { this.dialogOpen = false; this.onStoreChange(); },
        error: (e) => this.error = getApiErrorMessage(e, 'Create failed'),
      });
    }
  }

  onTableAction(event: { actionId: string; row: Category }): void {
    if (event.actionId === 'edit') {
      this.openDialog(event.row);
    } else if (event.actionId === 'delete') {
      if (!confirm('Delete this category?')) return;
      this.categoryService.delete(event.row.id).subscribe({
        next: () => this.onStoreChange(),
        error: (e) => this.error = getApiErrorMessage(e, 'Delete failed'),
      });
    }
  }
}
