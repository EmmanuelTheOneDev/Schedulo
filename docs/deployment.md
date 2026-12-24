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

- Managed (recommended): create a free **Aiven for Apache Kafka** service (no card). Copy the
  Kafka service URI, SASL user/password and CA certificate from the Aiven console.
- Or run Kafka on a VPS with `docker-compose.yml`.
- Or skip Kafka: set `SCHEDULO_KAFKA_ENABLED=false`. Booking still works, but no automatic emails are sent.

### Aiven settings used by this project

The Aiven project CA lives in `Schedulo/src/main/resources/aiven-ca.pem` and is packaged as
`aiven-truststore.p12` (public certificate only, password `changeit`). The Docker image copies it
to `/app/aiven-truststore.p12`.

```
KAFKA_BOOTSTRAP_SERVERS=<service>.<project>.a.aivencloud.com:<port>
SPRING_KAFKA_SECURITY_PROTOCOL=SASL_SSL
SPRING_KAFKA_SASL_MECHANISM=PLAIN
SPRING_KAFKA_SASL_JAAS_CONFIG=org.apache.kafka.common.security.plain.PlainLoginModule required username="avnadmin" password="<password>";
SPRING_KAFKA_SSL_TRUSTSTORE_LOCATION=/app/aiven-truststore.p12
SPRING_KAFKA_SSL_TRUSTSTORE_PASSWORD=changeit
SPRING_KAFKA_SSL_TRUSTSTORE_TYPE=PKCS12
SCHEDULO_KAFKA_ENABLED=true
```

## 3. Backend on Render

1. New Web Service -> connect the GitHub repo -> root directory `Schedulo` -> Runtime **Docker** (uses `Schedulo/Dockerfile`).
2. Environment variables:

```
SPRING_DATA_MONGODB_URI=mongodb+srv://...
KAFKA_BOOTSTRAP_SERVERS=<kafka bootstrap>
# Kafka SASL/TLS (Aiven values; see section 2)
SPRING_KAFKA_SECURITY_PROTOCOL=SASL_SSL
SPRING_KAFKA_SASL_MECHANISM=PLAIN
SPRING_KAFKA_SASL_JAAS_CONFIG=...
SPRING_KAFKA_SSL_TRUSTSTORE_LOCATION=/app/aiven-truststore.p12
SPRING_KAFKA_SSL_TRUSTSTORE_PASSWORD=changeit
SPRING_KAFKA_SSL_TRUSTSTORE_TYPE=PKCS12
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
# Optional: AI intake assistant (conversation only; never creates bookings)
AI_BASE_URL=https://opencode.ai/inference/go
AI_API_KEY=<backend-only key>
AI_MODEL=deepseek-v4.1-flash
AI_MAX_QUESTIONS=10
```

### AI intake boundary

`POST /api/ai/intake` runs a maximum of `AI_MAX_QUESTIONS` turns, collects a brief for the
provider (customer name, visit reason, preferred day and time), and injects the provider's real
open slots from `BookingService.checkAvailability` into the prompt. It can only return a proposed
slot or real alternatives for the chosen day. The customer then calls the existing
`POST /api/booking/book-meeting` after explicit confirmation; the AI never writes bookings.
`AI_API_KEY` stays on Render only and is never sent to the browser.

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
