import { Component, Input, Output, EventEmitter } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-dialog',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './dialog.component.html',
  styleUrls: ['./dialog.component.css'],
})
export class DialogComponent {
  @Input() open = false;
  @Input() title = '';
  @Input() showDefaultActions = true;
  @Input() closeOnOverlayClick = true;

  @Output() openChange = new EventEmitter<boolean>();
  @Output() save = new EventEmitter<void>();
  @Output() cancel = new EventEmitter<void>();

  close(): void {
    this.open = false;
    this.openChange.emit(false);
    this.cancel.emit();
  }

  emitSave(): void {
    this.save.emit();
  }

  onOverlayClick(): void {
    if (this.closeOnOverlayClick) this.close();
  }
}
