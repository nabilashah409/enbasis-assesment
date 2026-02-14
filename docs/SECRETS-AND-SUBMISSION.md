# Where to store passwords and secrets (for submission and Docker)

**Rule: never commit real passwords or API keys to the repo.** Your code is safe to push; secrets are supplied at run time.

---

## When developing or running Docker locally

1. **Create a `.env` file** in the project root (same folder as `docker-compose.yml`):

   ```bash
   # .env (do not commit – it’s in .gitignore)
   EMAIL_NOTIFICATIONS_ENABLED=true
   GMAIL_USER=your@gmail.com
   GMAIL_APP_PASSWORD=your-app-password
   # Optional: PRICESAPI_API_KEY=...
   ```

2. **Docker Compose** will read `.env` automatically and substitute `${GMAIL_USER}`, `${GMAIL_APP_PASSWORD}`, etc. into `docker-compose.yml`.

3. **`.env` is in `.gitignore`**, so it never gets pushed. Only `.env.example` (with no real values) is committed.

---

## When you push code for submission (e.g. assignment / GitHub)

- **Do not put real secrets in the repo.** Your `docker-compose.yml` already uses placeholders like `${GMAIL_APP_PASSWORD:-}`, so it works without a `.env`.
- **Commit:**
  - `.env.example` – lists which variables exist (no real values).
  - `.gitignore` – includes `.env` so local secrets aren’t committed.
- **Whoever runs the project** (you, a grader, a teammate) creates their own `.env` from `.env.example` and fills in their own passwords. No one needs your real Gmail app password.

---

## When you deploy Docker to a server or cloud

Secrets are provided by the **environment** where the app runs, not from the repo:

| Where you deploy | Where to store passwords |
|------------------|--------------------------|
| **Same machine, run by you** | `.env` file on that machine (not in repo). |
| **GitHub Actions / CI** | Repository **Secrets** (Settings → Secrets and variables → Actions). Add e.g. `GMAIL_USER`, `GMAIL_APP_PASSWORD`, then in the workflow pass them as env to the container. |
| **Heroku, Render, Railway, etc.** | **Config vars** / **Environment** in the dashboard. Set `GMAIL_USER`, `GMAIL_APP_PASSWORD`, `EMAIL_NOTIFICATIONS_ENABLED`, etc. |
| **AWS (ECS, Lambda, etc.)** | **Secrets Manager**, **Parameter Store**, or task/container **environment** in the task definition. |
| **Azure** | **Key Vault** or App Service **Application settings**. |
| **Your own server** | A `.env` on the server, or env vars in your process manager (systemd, docker run `-e`, etc.). |

So: **push code only; store passwords in the environment or secret store of the place that runs Docker.**

---

## Quick checklist for submission

1. [ ] `.env` is in `.gitignore` (so it’s never committed).
2. [ ] `.env.example` is committed and documents every variable (no real values).
3. [ ] No real passwords or API keys in `docker-compose.yml` or any committed file.
4. [ ] In your README or submission notes, add one line: “Copy `.env.example` to `.env` and set the variables (e.g. Gmail app password) to run with email.”

That way your submission is safe and anyone can run it with their own secrets.
