# Traveler backend

The backend uses MySQL at `jdbc:mysql://localhost:3306/travelerdb` by default.
Set `DB_URL` to use another connection URL. Start it from this directory with:

```powershell
.\mvnw.cmd spring-boot:run
```

Serve the `frontend` directory separately (for example, with VS Code Live Server).
Set `APP_CORS_ALLOWED_ORIGINS` to the frontend origin if it is not the configured
default.

## First administrator

Create and sign in to a regular account first. After the backend has started once
and created the `role` column, promote that account directly in the `travelerdb`
database:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
```

Replace the example address with the account's email, then sign in again. Public
sign-up always creates `USER` accounts. The admin dashboard is at
`frontend/admin/index.html`; its booking, service, and user-management APIs
require an authenticated `ADMIN` session. The dashboard prevents demoting the
last administrator.

The backend seeds the initial Sri Lankan hotel, transport, and travel catalog
once. Subsequent catalog changes are stored in the database.

## Agency agents

Public sign-up always creates a `USER`. In the admin dashboard, change an
existing account's role to `AGENT`, then use the Agencies section to create an
agency and assign that account to it. An agent can sign in to
`frontend/agent/index.html` to manage only that agency's listings and bookings.
Each agency can have one assigned agent account; deleting an agency also removes
its listings and returns its assigned account to the `USER` role.
