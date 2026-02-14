import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProductService, Product } from './product.service';
import { StoreService, Store } from '../stores/store.service';
import { CategoryService, Category } from '../categories/category.service';
import { PageCardComponent } from '../shared/components/page-card/page-card.component';
import { DataTableComponent } from '../shared/components/data-table/data-table.component';
import { DialogComponent } from '../shared/components/dialog/dialog.component';
import type { DataColumn, TableActionButton } from '../shared/models/data-table.model';
import { getApiErrorMessage } from '../shared/utils/api.util';

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [CommonModule, FormsModule, PageCardComponent, DataTableComponent, DialogComponent],
  templateUrl: './products.component.html',
})
export class ProductsComponent implements OnInit {
  stores: Store[] = [];
  categories: Category[] = [];
  products: Product[] = [];
  selectedStoreId: number | null = null;
  selectedCategoryId: number | null = null;
  loading = false;
  error = '';
  dialogOpen = false;
  editingProduct: Product | null = null;
  dialogCategories: Category[] = [];
  form = { name: '', description: '', price: 0, stock: 0, seller: '', restockAt: 10, storeId: 0, categoryId: 0 };

  tableColumns: DataColumn[] = [
    { key: 'name', label: 'Name' },
    { key: 'price', label: 'Price', type: 'currency' },
    { key: 'stock', label: 'Stock', type: 'number' },
    { key: 'seller', label: 'Seller' },
  ];

  tableActions: TableActionButton[] = [
    { id: 'edit', label: 'Edit', class: 'secondary' },
    { id: 'delete', label: 'Delete', class: 'danger' },
  ];

  constructor(
    private productService: ProductService,
    private storeService: StoreService,
    private categoryService: CategoryService,
  ) {}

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
    this.products = [];
    this.selectedCategoryId = null;
    if (this.selectedStoreId == null) return;
    this.categoryService.listByStore(this.selectedStoreId).subscribe({
      next: (list) => this.categories = list,
    });
    this.loadProducts();
  }

  loadProducts(): void {
    if (this.selectedStoreId == null) return;
    this.loading = true;
    this.error = '';
    this.productService.list(this.selectedStoreId, this.selectedCategoryId ?? undefined).subscribe({
      next: (list) => { this.products = list; this.loading = false; },
      error: (e) => { this.error = getApiErrorMessage(e, 'Failed'); this.loading = false; },
    });
  }

  openDialog(product: Product | null): void {
    this.editingProduct = product;
    const storeId = product ? product.storeId : (this.selectedStoreId ?? 0);
    const categoryId = product ? product.categoryId : (this.categories[0]?.id ?? 0);
    this.form = {
      name: product ? product.name : '',
      description: product ? (product.description ?? '') : '',
      price: product ? product.price : 0,
      stock: product ? product.stock : 0,
      seller: product ? (product.seller ?? '') : '',
      restockAt: product ? product.restockAt : 10,
      storeId,
      categoryId,
    };
    this.loadDialogCategories(storeId);
    this.dialogOpen = true;
  }

  onDialogStoreChange(): void {
    this.loadDialogCategories(this.form.storeId);
    this.form.categoryId = 0;
  }

  loadDialogCategories(storeId: number): void {
    if (!storeId) { this.dialogCategories = []; return; }
    this.categoryService.listByStore(storeId).subscribe({
      next: (list) => {
        this.dialogCategories = list;
        if (list.length && !list.some(c => c.id === this.form.categoryId)) {
          this.form.categoryId = list[0].id;
        }
      },
    });
  }

  submitDialog(): void {
    if (!this.form.name.trim() || this.form.storeId === 0 || this.form.categoryId === 0) {
      this.error = 'Name, store and category are required';
      return;
    }
    this.error = '';
    const body = {
      ...this.form,
      storeId: this.form.storeId,
      categoryId: this.form.categoryId,
      price: Number(this.form.price),
      stock: Number(this.form.stock) || 0,
      restockAt: Number(this.form.restockAt) || 10,
    };
    if (this.editingProduct) {
      this.productService.update(this.editingProduct.id, body).subscribe({
        next: () => { this.dialogOpen = false; this.loadProducts(); },
        error: (e) => this.error = getApiErrorMessage(e, 'Update failed'),
      });
    } else {
      this.productService.create(body).subscribe({
        next: () => { this.dialogOpen = false; this.loadProducts(); },
        error: (e) => this.error = getApiErrorMessage(e, 'Create failed'),
      });
    }
  }

  onTableAction(event: { actionId: string; row: Product }): void {
    if (event.actionId === 'edit') {
      this.openDialog(event.row);
    } else if (event.actionId === 'delete') {
      if (!confirm('Delete this product?')) return;
      this.productService.delete(event.row.id).subscribe({
        next: () => this.loadProducts(),
        error: (e) => this.error = getApiErrorMessage(e, 'Delete failed'),
      });
    }
  }
}
