# Debug: Why email isn’t being sent

## 1. Enable email and set Gmail SMTP

Email is **off** unless you set:

- `EMAIL_NOTIFICATIONS_ENABLED=true`
- `GMAIL_USER=your@gmail.com` (the Gmail address to send from)
- `GMAIL_APP_PASSWORD=xxxx xxxx xxxx xxxx` (App Password from [Google Account → Security → App passwords](https://myaccount.google.com/apppasswords))

**Docker:** set env when running (e.g. in `docker-compose.yml` under `backend.environment` or in a `.env` file):

```yaml
EMAIL_NOTIFICATIONS_ENABLED: "true"
GMAIL_USER: "your@gmail.com"
GMAIL_APP_PASSWORD: "your-16-char-app-password"
```

**Local run:** export before starting the app:

```bash
export EMAIL_NOTIFICATIONS_ENABLED=true
export GMAIL_USER=your@gmail.com
export GMAIL_APP_PASSWORD='xxxx xxxx xxxx xxxx'
```

Restart the backend after changing env.

---

## 2. Trigger email with curl

Backend must be up (e.g. `http://localhost:8080`). Replace with your base URL if different.

### Get a JWT (admin from seed: `admin` / `password`)

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password"}' \
  | jq -r '.token')
echo "Token: $TOKEN"
```

If you don’t have `jq`:

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password"}'
```

Copy the `token` value from the JSON into a variable or use it in the next curl.

### Option A: Trigger the low-stock notification job (sends for all current low-stock items)

```bash
curl -s -X POST http://localhost:8080/api/restock/send-low-stock-notifications \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

Only sends if there are products below restock threshold. If none, no email is attempted.

### Option B: Reduce stock so one product goes below threshold (then email is sent from that API call)

First get a store product id (e.g. from `GET /api/stores`, then `GET /api/products?storeId=1`, use an `id` from the list). Then:

```bash
# Replace 1 with a real store product id
curl -s -X PATCH "http://localhost:8080/api/products/1/stock" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"quantityDelta": -100, "reason": "sale"}'
```

If the new stock is below that product’s restock threshold, the backend will try to send a low-stock email.

### Option C: Simulate sales (randomly reduces stock on up to 5 products; may trigger low-stock)

```bash
curl -s -X POST http://localhost:8080/api/restock/simulate-sales \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

---

## 3. Check backend logs

Watch backend stdout (e.g. `docker compose logs -f backend` or your IDE console). The app logs why email was skipped or that it was sent.

| Log message | Meaning |
|-------------|--------|
| `Email skipped: app.notifications.email-enabled is false` | Turn on with `EMAIL_NOTIFICATIONS_ENABLED=true`. |
| `Email skipped: set GMAIL_USER (and GMAIL_APP_PASSWORD for Gmail SMTP)` | Set `GMAIL_USER` and `GMAIL_APP_PASSWORD` (App Password from Google Account). |
| `No emails sent: recipients have no email address set in profile` | Recipients (OWNERs + store access users) have no `email` set in DB. Add email to user profile. |
| `Email sent to <addr> for store <id>: <subject>` | Email was sent successfully. |
| `Failed to send email to <addr>: <message>` | Gmail SMTP error (e.g. wrong app password, 2FA not enabled). Check `<message>`. |

To see the “skipped” debug line you may need to set logging level:

```yaml
# application.yml or env
logging:
  level:
    com.example.app.service.EmailService: DEBUG
```

---

## 4. Recipients must have an email

Low-stock emails go to:

- All users with role `OWNER`, and  
- Users with access to the store  

Each of these users must have `email` set (e.g. in `users` table or via profile/API). The seed user `admin` often has no email; add one in the DB or via your app’s user/profile API if you have one.

---

## Quick checklist

1. [ ] `EMAIL_NOTIFICATIONS_ENABLED=true`
2. [ ] `GMAIL_USER` and `GMAIL_APP_PASSWORD` set (App Password from Google Account)
3. [ ] Backend restarted after env change
4. [ ] At least one recipient user has `email` set
5. [ ] For Option A: there are products below restock threshold
6. [ ] Check backend logs after the curl (see table above)
