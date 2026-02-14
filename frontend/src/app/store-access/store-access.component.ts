import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { UserService, User } from '../users/user.service';
import { StoreService, Store } from '../stores/store.service';
import { PageCardComponent } from '../shared/components/page-card/page-card.component';
import { getApiErrorMessage } from '../shared/utils/api.util';

@Component({
  selector: 'app-store-access',
  standalone: true,
  imports: [CommonModule, PageCardComponent],
  templateUrl: './store-access.component.html',
})
export class StoreAccessComponent implements OnInit {
  users: User[] = [];
  stores: Store[] = [];
  /** user id -> set of store ids */
  accessByUser: Map<number, Set<number>> = new Map();
  loading = false;
  loadingAccess = false;
  error = '';
  savingId: number | null = null;

  constructor(
    private userService: UserService,
    private storeService: StoreService,
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.userService.list().subscribe({
      next: (users) => {
        this.users = users;
        this.storeService.list().subscribe({
          next: (stores) => {
            this.stores = stores;
            this.loadAccessForAll();
            this.loading = false;
          },
          error: (e) => {
            this.error = getApiErrorMessage(e, 'Failed to load stores');
            this.loading = false;
          },
        });
      },
      error: (e) => {
        this.error = getApiErrorMessage(e, 'Failed to load users');
        this.loading = false;
      },
    });
  }

  loadAccessForAll(): void {
    this.loadingAccess = true;
    let done = 0;
    const total = this.users.length;
    if (total === 0) {
      this.loadingAccess = false;
      return;
    }
    this.users.forEach((u) => {
      this.userService.getStoreIds(u.id).subscribe({
        next: (ids) => {
          this.accessByUser.set(u.id, new Set(ids));
          done++;
          if (done === total) this.loadingAccess = false;
        },
        error: () => {
          this.accessByUser.set(u.id, new Set());
          done++;
          if (done === total) this.loadingAccess = false;
        },
      });
    });
  }

  hasAccess(userId: number, storeId: number): boolean {
    return this.accessByUser.get(userId)?.has(storeId) ?? false;
  }

  toggle(userId: number, storeId: number): void {
    const set = this.accessByUser.get(userId);
    if (!set) return;
    if (set.has(storeId)) {
      set.delete(storeId);
    } else {
      set.add(storeId);
    }
    this.accessByUser.set(userId, new Set(set));
  }

  save(user: User): void {
    const storeIds = Array.from(this.accessByUser.get(user.id) ?? []);
    this.savingId = user.id;
    this.error = '';
    this.userService.setStoreAccess(user.id, storeIds).subscribe({
      next: (ids) => {
        this.accessByUser.set(user.id, new Set(ids));
        this.savingId = null;
      },
      error: (e) => {
        this.error = getApiErrorMessage(e, 'Failed to save');
        this.savingId = null;
      },
    });
  }

  isOwner(user: User): boolean {
    return user.role === 'OWNER';
  }
}
