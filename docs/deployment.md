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
AI_TEMPERATURE=0.3
AI_RESPONSE_FORMAT=json_object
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

## 4b. Leaving the Mailtrap sandbox (real inbox delivery)

The sandbox host `sandbox.smtp.mailtrap.io` only captures messages inside Mailtrap and never delivers them.
To send real email to providers' inboxes:

1. In Mailtrap, open **Domains** (Sending Domains) -> add your domain -> add the DNS records it shows
   (4 CNAME records: domain verification, 2x DKIM, tracking, plus the DMARC TXT record) -> click **Verify DNS records**.
   DNS propagation can take 15 minutes to 24 hours.
2. Open **Live Sending -> Sending Setup** -> choose the verified domain -> **Transactional** stream ->
   toggle **SMTP** -> copy the credentials.
   - Host: `live.smtp.mailtrap.io` (EU accounts: `live.smtp.eu.mailtrap.io`)
   - Username: `api`
   - Password: the API token shown on that page
   - Ports: `587` (Mailtrap's recommendation), `2525`, `25`, `465`.
     Render Free web services block outbound SMTP on ports `25`, `465` and `587`, so use `2525`
     with STARTTLS.
3. In Render -> `schedulo-api` -> **Environment**, update:

```
SMTP_HOST=live.smtp.mailtrap.io
SMTP_PORT=2525
SMTP_USERNAME=api
SMTP_PASSWORD=<live API token from Mailtrap>
NOTIFICATION_EMAIL_FROM=no-reply@yourdomain.com
SMTP_AUTH=true
SMTP_STARTTLS_ENABLE=true
```

`NOTIFICATION_EMAIL_FROM` must be an address on the verified domain. Save the variables, let Render
rebuild and deploy, book a test appointment, and check the provider inbox (plus Mailtrap -> Email Logs).

To turn email off completely while keeping bookings working, set `SCHEDULO_KAFKA_ENABLED=false` in Render
and redeploy; the booking event publisher and notification listener are disabled.
`notification.delivery.external-enabled=false` additionally removes the `EmailSender` bean.

### Free SMTP alternatives that work on Render Free

Render Free blocks outbound SMTP on ports `25`, `465` and `587`; use a provider port that is allowed
(such as `2525` or `2587`) with STARTTLS.

| Provider | Free limit | Host / port | Username | Password |
| --- | --- | --- | --- | --- |
| Mailtrap Live Sending | 150/day, 4,000/month, 1 domain | `live.smtp.mailtrap.io` / `2525` | `api` (or the value shown in Sending Setup -> SMTP) | API token |
| Brevo | 300/day | `smtp-relay.brevo.com` / `2525` | SMTP login shown in Brevo (e.g. `caaa97001@smtp-brevo.com`) | SMTP key |
| Resend | 3,000/month (100/day) | `smtp.resend.com` / `2587` | `resend` | API key |

Mailtrap's Free plan already includes live sending; the upgrade prompt appears when adding more than
one sending domain. Add the DNS records for the existing domain, verify it, and set the Render variables
above with `SMTP_PORT=2525`.

Brevo notes for Render Free:
- Brevo's **Security -> Authorized IPs** blocks SMTP keys from unknown IPs by default. Render Free has
  dynamic egress IPs, so turn off **Blocking unauthorized IP addresses** for SMTP keys there (or
  authorize the caller's IPs).
- A verified freemail sender (e.g. a Gmail address) works for testing, but Brevo rewrites the visible
  `From` to a `@<id>.brevosend.com` address. Authenticate a custom domain for branded `From` addresses.
- The Brevo SMTP username is the login shown under **SMTP & API -> SMTP Settings**, not the account
  email.

## 5. Local check

```
cd Schedulo
docker compose up -d        # MongoDB + Kafka
mvn spring-boot:run          # uses localhost defaults
```

Frontend: `npm run dev` (proxies `/api` to `localhost:8080`).
