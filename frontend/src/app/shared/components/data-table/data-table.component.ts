import { Component, Input, Output, EventEmitter } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { DataColumn, TableActionButton, TableActionEvent } from '../../models/data-table.model';

@Component({
  selector: 'app-data-table',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './data-table.component.html',
  styleUrls: ['./data-table.component.css'],
})
export class DataTableComponent<T extends Record<string, unknown>> {
  @Input() columns: DataColumn[] = [];
  @Input() data: T[] = [];
  @Input() actionButtons: TableActionButton[] = [];
  @Input() selectable = false;
  @Input() loading = false;
  @Input() trackByKey = 'id';

  @Output() action = new EventEmitter<TableActionEvent<T>>();
  @Output() selectionChange = new EventEmitter<T[]>();

  selectedRows: T[] = [];

  trackByRow(row: T): unknown {
    return row[this.trackByKey as keyof T];
  }

  getCellValue(row: T, col: DataColumn): string {
    const val = row[col.key as keyof T];
    if (val == null) return '—';
    if (col.type === 'currency' && typeof val === 'number') return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(val);
    if (col.type === 'number' && typeof val === 'number') return String(val);
    if (col.type === 'date' && (typeof val === 'string' || val instanceof Date)) {
      try {
        const d = typeof val === 'string' ? new Date(val) : val;
        return isNaN(d.getTime()) ? String(val) : d.toLocaleDateString(undefined, { dateStyle: 'short' });
      } catch { return String(val); }
    }
    return String(val);
  }

  onAction(actionId: string, row: T): void {
    this.action.emit({ actionId, row });
  }

  isAllSelected(): boolean {
    return this.data.length > 0 && this.selectedRows.length === this.data.length;
  }

  isSelected(row: T): boolean {
    return this.selectedRows.includes(row);
  }

  toggleSelectAll(event: Event): void {
    const checked = (event.target as HTMLInputElement).checked;
    this.selectedRows = checked ? [...this.data] : [];
    this.selectionChange.emit(this.selectedRows);
  }

  toggleSelect(row: T): void {
    const idx = this.selectedRows.indexOf(row);
    if (idx === -1) this.selectedRows.push(row);
    else this.selectedRows.splice(idx, 1);
    this.selectedRows = [...this.selectedRows];
    this.selectionChange.emit(this.selectedRows);
  }
}
