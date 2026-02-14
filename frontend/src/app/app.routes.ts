import { Routes } from '@angular/router';
import { authGuard } from './auth/auth.guard';
import { ownerGuard } from './auth/owner.guard';
import { LoginComponent } from './auth/login.component';
import { SignupComponent } from './auth/signup.component';
import { LayoutComponent } from './layout/layout.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { ProductsComponent } from './products/products.component';
import { CategoriesComponent } from './categories/categories.component';
import { StoresComponent } from './stores/stores.component';
import { RestockReportComponent } from './restock/restock-report.component';
import { RestockOrdersComponent } from './restock-orders/restock-orders.component';
import { StoreAccessComponent } from './store-access/store-access.component';
import { SettingsComponent } from './settings/settings.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'signup', component: SignupComponent },
  {
    path: '',
    component: LayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: DashboardComponent },
      { path: 'products', component: ProductsComponent },
      { path: 'categories', component: CategoriesComponent },
      { path: 'stores', component: StoresComponent },
      { path: 'restock', component: RestockReportComponent },
      { path: 'restock-orders', component: RestockOrdersComponent },
      { path: 'store-access', component: StoreAccessComponent, canActivate: [ownerGuard] },
      { path: 'settings', component: SettingsComponent },
    ],
  },
  { path: '**', redirectTo: '' },
];
