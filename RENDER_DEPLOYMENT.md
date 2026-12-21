# Deploy WebHead backend to Render

The backend is a Spring Boot Docker application. It uses PostgreSQL and Flyway migrations.

## 1. Push the repository

Push the repository to GitHub or GitLab, including:

- `Dockerfile`
- `render.yaml`
- `pom.xml`
- `src/`

Do not commit `.env` files or secrets.

## 2. Create resources in Render

From the Render dashboard:

1. Create a PostgreSQL database.
2. Create a new Web Service.
3. Select Docker as the runtime and point it at this repository.
4. Set the root directory to the repository root.
5. Set the Dockerfile path to `Dockerfile`.

The included `render.yaml` can alternatively be deployed with Render Blueprint from this repository.

## 3. Required environment variables

Set these variables in the Render Web Service:

| Variable | Value |
|---|---|
| `DB_URL` | JDBC PostgreSQL URL, for example `jdbc:postgresql://host:5432/webhead?sslmode=require` |
| `DB_USERNAME` | PostgreSQL username |
| `DB_PASSWORD` | PostgreSQL password |
| `FRONTEND_URL` | Exact Netlify origin, for example `https://your-site.netlify.app` |
| `JWT_SECRET` | A random secret of at least 32 characters |
| `GOOGLE_CLIENT_ID` | Google OAuth 2.0 web client ID |
| `GOOGLE_CLIENT_SECRET` | Google OAuth 2.0 web client secret |

Optional variables:

| Variable | Default |
|---|---|
| `PORT` | Render supplies this automatically |
| `JWT_ACCESS_TOKEN_MINUTES` | `15` |
| `JWT_REFRESH_TOKEN_DAYS` | `30` |
| `RESOURCE_STORAGE_DIRECTORY` | `/tmp/webhead/resources` on the Render service |

If Render provides `DATABASE_URL` rather than a JDBC URL, set `DB_URL` explicitly as `jdbc:postgresql://...`. Do not use `postgres://` or `postgresql://` as the JDBC `DB_URL` value.

## 4. Database setup

Create a PostgreSQL database through Render. Flyway creates and updates the application tables automatically on startup. The application sets `spring.jpa.hibernate.ddl-auto=validate`, so Hibernate does not silently modify the schema.

The JDBC URL must match the Render database host and include SSL if required:

```text
jdbc:postgresql://<host>:<port>/<database>?sslmode=require
```

## 5. Google OAuth configuration

Add this exact backend callback URL to the Google OAuth web client:

```text
https://<your-render-service>.onrender.com/login/oauth2/code/google
```

Add custom-domain variants too if the backend is exposed through a custom domain.

Set:

```text
FRONTEND_URL=https://<netlify-site>.netlify.app
```

Do not set `FRONTEND_URL` to the backend URL. It is used for CORS and Google popup postMessage origin validation.

Multiple frontend origins can be comma-separated:

```text
FRONTEND_URL=https://app.example.com,https://preview.example.netlify.app
```

## 6. Netlify frontend values

Set these in Netlify:

```text
VITE_BACKEND_ORIGIN=https://<your-render-service>.onrender.com
VITE_API_BASE_URL=https://<your-render-service>.onrender.com/api
```

Both must use HTTPS. Redeploy Netlify after changing them.

## 7. Health check

Render health check path:

```text
/actuator/health
```

Expected successful response:

```json
{"status":"UP"}
```

## 8. PDF uploads

The service stores uploaded PDFs under `RESOURCE_STORAGE_DIRECTORY`. The Render filesystem is ephemeral unless Render Persistent Disks are configured. For durable production PDFs, replace `ResourceFileStorage` with object storage such as S3-compatible storage.

## 9. Verification checklist

- Database migration completes without permission or missing-database errors.
- `/actuator/health` returns UP.
- Swagger is reachable at `/swagger-ui/index.html` if needed.
- Netlify origin appears in backend CORS configuration.
- Google OAuth callback is exactly the public Render HTTPS URL.
- JWT secret is a unique random value, not the development default.
