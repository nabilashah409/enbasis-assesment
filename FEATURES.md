# Feature summary (roles, stock audit, supplier, restock, bulk, notifications)

## 1. Roles & permissions

- **Roles:** `OWNER`, `MANAGER`, `VIEWER` (stored on `users.role`).
- **OWNER:** manage stores, categories, users.
- **MANAGER:** manage products, stock.
- **VIEWER:** read-only (list/get only).
- Login/register response includes `role`. Backend enforces permissions on mutate endpoints.
- **APIs:** `GET /api/users` (Owner), `PATCH /api/users/{id}/role` (Owner, body: `{ "role": "MANAGER" }`).

## 2. Stock movement reasons + history

- **Reasons:** `SALE`, `RETURN`, `DAMAGE`, `CORRECTION`, `RESTOCK`.
- Every stock change is recorded in `stock_movements` (product_id, quantity_delta, reason, created_at, created_by_id).
- Product create/update that changes stock records a movement with reason `CORRECTION`.
- **APIs:**
  - `GET /api/products/{id}/stock-history?limit=50` — list movements for a product (newest first).
  - `POST /api/products/{id}/stock` — adjust stock with reason (body: `{ "quantityDelta": 5, "reason": "RESTOCK" }`).

## 3. Supplier / cost / lead time

- **Product fields:** `supplier`, `cost_price`, `lead_time_days`.
- Restock report includes `leadTimeDays` and `estimatedArrivalAt` (now + lead_time_days).
- Product request/response and list include these fields; use them on dashboard for “If you restock now, arrival in X days” and for “low stock + long lead time = urgent”.

## 4. Reorder suggestions + CSV export

- **Rule:** `suggestedOrderQty = max(0, restockAt * 2 - stock)`.
- Restock report item includes: `suggestedOrderQty`, `leadTimeDays`, `estimatedArrivalAt`, `estimatedDaysUntilOutOfStock`.
- **API:** `GET /api/restock/report/csv?storeId=...` — same report as CSV attachment for sending to supplier.

## 5. Price history & alerts

- Each restock report run records `price_history` (product_id, our_price, market_price, recorded_at).
- **Competitor alert:** when current market price is ≥10% below previous recorded market price, an in-app notification is created for the current user (“Competitor dropped price 10%: …”).
- **API:** `GET /api/products/{id}/price-history?limit=30` — for sparkline/trend (our_price + market_price over time).

## 6. Bulk operations

- **APIs:**
  - `PATCH /api/products/bulk/price` — body: `{ "productIds": [1,2,3], "price": 29.99 }`.
  - `PATCH /api/products/bulk/stock` — body: `{ "productIds": [1,2,3], "quantityDelta": 10, "reason": "RESTOCK" }` (records one movement per product).
- CSV import: not implemented; export is restock report CSV above. Product list can be exported by calling GET products and building CSV on the client if needed.

## 7. Soft deletes + archive

- Products are not hard-deleted. **Archive:** set `archived_at = now()`.
- **API:** `DELETE /api/products/{id}` — archives the product (same as archive).
- List products: default is non-archived only; use `?includeArchived=true` to include archived.

## 8. Basic forecasting

- **Estimated days until out of stock:** from last N days of stock movements, average daily decrease; then `ceil(currentStock / avgDailyDecrease)`.
- Exposed in restock report as `estimatedDaysUntilOutOfStock` (null if no recent negative movements or no data).

## 9. Notifications (in-app)

- **Types:** `LOW_STOCK`, `PRICE_ALERT`, `DAILY_RESTOCK`.
- **Low stock:** created when a stock adjustment brings stock below `restock_at` (for the user who made the adjustment).
- **Price alert:** created when viewing restock report and competitor price dropped ≥10% (for current user).
- **Daily snapshot:** optional; set `app.notifications.daily-restock=true` (and cron `app.notifications.daily-restock-cron`). At 8am (default) every user gets one notification with counts (low stock, underpriced, overpriced).
- **APIs:**
  - `GET /api/notifications?limit=50`
  - `GET /api/notifications/unread-count`
  - `POST /api/notifications/{id}/read`
  - `POST /api/notifications/read-all`

---

## DB migration (V2)

- `users.role` (OWNER/MANAGER/VIEWER).
- `products.supplier`, `cost_price`, `lead_time_days`, `archived_at`.
- `stock_movements` table.
- `price_history` table.
- `notifications` table.
- Admin user `admin` set to OWNER.

## Frontend notes

- **Auth:** Store and use `role` from login/register; hide or disable Stores/Categories/Users management for non-Owner; hide product/create/edit/delete and stock adjust for Viewer.
- **Products:** Add supplier, cost price, lead time to form and table; optional “Include archived” checkbox; “Archive” instead of “Delete” in UI.
- **Restock report:** Show suggested order, lead time, estimated arrival, estimated days until out of stock; add “Export CSV” button (link to `GET /api/restock/report/csv` with auth).
- **Product detail:** “Stock history” (call `GET .../stock-history`) and “Price history” (call `GET .../price-history`) for timeline/sparkline.
- **Stock adjust:** Form with quantity delta and reason (SALE, RETURN, DAMAGE, CORRECTION, RESTOCK).
- **Bulk:** Bulk edit price and bulk adjust stock (multi-select + single price or quantity+reason).
- **Notifications:** Bell icon with unread count; dropdown or page listing notifications; mark read / mark all read.
