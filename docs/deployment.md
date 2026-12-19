# Deployment guide (free tiers)

Schedulo deploys as two apps plus three services:

| Piece | Free option |
| --- | --- |
| Frontend (React/Vite) | Vercel (or Netlify) |
| Backend (Spring Boot) | Render web service (Docker) |
| Database | MongoDB Atlas M0 |
| Kafka | Upstash Kafka or Redpanda Cloud (or disable Kafka) |
| SMTP | Mailtrap sandbox for testing, Mailtrap Sending/Brevo/Resend for real email |

Free tiers sleep or throttle, so the first request after idle can be slow.

## 1. MongoDB Atlas

1. Create an M0 cluster and a database user.
2. Allow the backend host's IP: Render has no static egress IP on the free plan, so use `0.0.0.0/0` (or Atlas's own allow-any setting).
3. Connection string: `mongodb+srv://<user>:<pass>@<cluster-host>/schedulo?retryWrites=true&w=majority`
   (the database name `/schedulo` matters; without it Spring uses `test`).

## 2. Kafka

- Managed (recommended): create a free Upstash Kafka or Redpanda Cloud cluster and copy the bootstrap servers plus the SASL username/password.
- Or run Kafka on a VPS with `docker-compose.yml`.
- Or skip Kafka: set `SCHEDULO_KAFKA_ENABLED=false`. Booking still works, but no automatic emails are sent.

## 3. Backend on Render

1. New Web Service -> connect the GitHub repo -> root directory `Schedulo` -> Runtime **Docker** (uses `Schedulo/Dockerfile`).
2. Environment variables:

```
SPRING_DATA_MONGODB_URI=mongodb+srv://...
KAFKA_BOOTSTRAP_SERVERS=<kafka bootstrap>
# Kafka SASL (managed providers; names depend on provider, e.g. Upstash needs these)
KAFKA_SECURITY_PROTOCOL=SASL_SSL
KAFKA_SASL_MECHANISM=SCRAM-SHA-256
KAFKA_SASL_JAAS_CONFIG=org.apache.kafka.common.security.scram.ScramLoginModule required username="..." password="...";
SCHEDULO_KAFKA_ENABLED=true
SMTP_HOST=...
SMTP_PORT=587
SMTP_USERNAME=...
SMTP_PASSWORD=...
SMTP_AUTH=true
SMTP_STARTTLS_ENABLE=true
NOTIFICATION_EMAIL_FROM=no-reply@yourdomain.com
NOTIFICATION_WHATSAPP_ENABLED=false
SCHEDULO_CORS_ALLOWED_ORIGINS=https://your-frontend.vercel.app
```

The app listens on the host's `PORT` (see `server.port` in `application.properties`).

## 4. Frontend on Vercel

1. Import the frontend repo/directory (framework preset: Vite).
2. Environment variable: `VITE_API_BASE_URL=https://your-backend.onrender.com`
3. `vercel.json` rewrites every path to `index.html` so React Router deep links work.

## 5. Local check

```
cd Schedulo
docker compose up -d        # MongoDB + Kafka
mvn spring-boot:run          # uses localhost defaults
```

Frontend: `npm run dev` (proxies `/api` to `localhost:8080`).
