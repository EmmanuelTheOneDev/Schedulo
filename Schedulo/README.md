# Schedulo

Schedulo is a Spring Boot REST API for service providers to publish appointment services and availability, and for customers to find available time slots and book meetings. It stores application data in MongoDB and can send booking confirmations asynchronously by email and WhatsApp.

## Features

- Register and log in users.
- Register provider services and update business details, pricing, appointment duration, and working hours.
- Check availability and book an appointment using a service slug.
- Publish confirmed-booking events to Kafka using a MongoDB-backed outbox.
- Deliver provider confirmations over email and WhatsApp, with per-channel persistence, retry handling, and duplicate-event protection.
- Return API results using a shared `status`/`data` response structure and handle application exceptions centrally.

## Technology

- Java 21
- Maven
- Spring Boot 4.2.0-M2 and Spring Web
- Spring Data MongoDB
- Spring for Apache Kafka
- Spring Mail and Spring RestClient
- Jakarta Bean Validation and Lombok

## Requirements

- JDK 21
- Maven 3.9 or later
- MongoDB
- Kafka, unless Kafka processing is disabled for local API development
- SMTP credentials and Meta WhatsApp Cloud API credentials for real notification delivery

The repository does not include a Maven wrapper. Ensure `mvn` is available on your `PATH`.

## Build, test, and run

Run these commands from the project root:

```shell
mvn clean test
mvn spring-boot:run
```

The API listens on `http://localhost:8080` by default. To package the application:

```shell
mvn package
```

Tests disable Kafka in `src/test/resources/application.properties`; they do not require a live Kafka broker. MongoDB-backed tests use the configured MongoDB connection, so make a test database available as needed.

For API-only local development without a Kafka broker, set `SCHEDULO_KAFKA_ENABLED=false`. In this mode, the booking event publisher and notification listener are disabled, so booking notifications will not be processed.

## Configuration

Configuration is defined in `src/main/resources/application.properties`. Supply deployment-specific values through environment variables; do not commit credentials.

| Environment variable | Purpose | Default |
| --- | --- | --- |
| `SPRING_DATA_MONGODB_URI` | MongoDB connection URI | Spring Boot default |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker address | `localhost:9092` |
| `SCHEDULO_KAFKA_ENABLED` | Enable Kafka topic, outbox relay, and listener | `true` |
| `SCHEDULO_KAFKA_BOOKING_CREATED_TOPIC` | Booking event topic | `booking-created` |
| `SCHEDULO_KAFKA_NOTIFICATION_GROUP_ID` | Notification consumer group | `schedulo-notifications` |
| `SCHEDULO_KAFKA_CONSUMER_ATTEMPTS` | Kafka listener delivery attempts | `5` |
| `SCHEDULO_KAFKA_OUTBOX_POLL_INTERVAL_MS` | Outbox polling delay | `1000` |
| `SCHEDULO_KAFKA_TOPIC_PARTITIONS` | Created topic partition count | `1` |
| `SCHEDULO_KAFKA_TOPIC_REPLICAS` | Created topic replication factor | `1` |
| `SMTP_HOST` | SMTP server hostname | `localhost` |
| `SMTP_PORT` | SMTP server port | `587` |
| `SMTP_USERNAME` | SMTP username; also the default sender address | empty |
| `SMTP_PASSWORD` | SMTP password | empty |
| `SMTP_AUTH` | Enable SMTP authentication | `true` |
| `SMTP_STARTTLS_ENABLE` | Enable SMTP STARTTLS | `true` |
| `NOTIFICATION_EMAIL_FROM` | Email sender address | `SMTP_USERNAME` |
| `META_WHATSAPP_BASE_URL` | Meta Graph API base URL | `https://graph.facebook.com` |
| `META_WHATSAPP_PHONE_NUMBER_ID` | WhatsApp Business phone number ID | empty |
| `META_WHATSAPP_ACCESS_TOKEN` | WhatsApp API access token | empty |
| `META_WHATSAPP_API_VERSION` | Meta Graph API version | empty |
| `META_WHATSAPP_TEMPLATE_NAME` | Approved WhatsApp template | `booking_confirmation` |
| `META_WHATSAPP_TEMPLATE_LANGUAGE` | WhatsApp template language | `en_US` |

Kafka is enabled by default. Configure a reachable broker and the required email/WhatsApp credentials for end-to-end booking notification delivery. Notification sender adapters are enabled by default; their credentials should be configured before real bookings are processed.

## HTTP API

All endpoints accept and return JSON. Successful responses use the common wrapper:

```json
{
  "status": true,
  "data": {}
}
```

| Method | Path | Purpose | Success status |
| --- | --- | --- | --- |
| `POST` | `/api/user/register` | Register a user | `201 Created` |
| `POST` | `/api/user/login` | Log in a user | `200 OK` |
| `POST` | `/api/userId/new-service-name` | Register a provider service | `201 Created` |
| `PUT` | `/api/userId/business-name` | Update a provider's business name | `200 OK` |
| `PUT` | `/api/userId/update-service-name` | Update a service name | `200 OK` |
| `PUT` | `/api/userId/price-per-chunk` | Update the service price | `200 OK` |
| `PUT` | `/api/userId/time-chunk` | Update the appointment duration | `200 OK` |
| `PUT` | `/api/userId/working-time` | Update working-hour boundaries | `200 OK` |
| `POST` | `/api/booking/availability` | Check available slots for a service slug | `200 OK` |
| `POST` | `/api/booking/book-meeting` | Book an appointment | `201 Created` |

The provider routes use `/api/userId` as their literal base path; provider/user IDs are supplied in the request body. Request DTOs under `src/main/java/com/schedulo/modules` define the complete fields and validation rules.

### Example requests

Register a user:

```http
POST /api/user/register
Content-Type: application/json

{
  "email": "jordan@example.com",
  "fullName": "Jordan Lee",
  "phoneNumber": "+15551234567",
  "password": "change-me"
}
```

Check availability using a previously registered service slug:

```http
POST /api/booking/availability
Content-Type: application/json

{
  "slug": "consultation"
}
```

Book an appointment. `startMinute` and `endMinute` are minutes from midnight; `day` is a `DaysOfTheWeek` enum value such as `MONDAY`.

```http
POST /api/booking/book-meeting
Content-Type: application/json

{
  "slug": "consultation",
  "day": "MONDAY",
  "startMinute": 540,
  "endMinute": 570,
  "name": "Jordan Lee",
  "description": "Initial consultation"
}
```

## Booking notification flow

1. A confirmed booking is persisted with an event-pending marker.
2. The scheduled outbox publisher sends a `BookingCreatedEvent` to the configured Kafka topic and marks it published after Kafka acknowledges it. Failed publishes remain eligible for retry.
3. The Kafka listener passes the event to the notification service. Listener failures are retried with exponential backoff and eventually routed to a dead-letter topic with the `.DLT` suffix.
4. The notification service loads the provider owner's email and phone number, then tracks email and WhatsApp delivery independently. MongoDB records each channel's status and attempts, and successful channel records prevent duplicate sends when an event is redelivered.

## Project structure

```text
src/
├── main/
│   ├── java/com/schedulo/
│   │   ├── common/                 # Kafka configuration, exceptions, API response and mappers
│   │   ├── modules/
│   │   │   ├── auth/               # User registration and login
│   │   │   ├── bookings/           # Availability, bookings, Kafka events and outbox
│   │   │   ├── notification/       # Notification records, service and delivery adapters
│   │   │   └── provider/           # Provider services, pricing and working hours
│   │   └── ScheduloApplication.java
│   └── resources/application.properties
└── test/
    ├── java/                       # Unit and Spring Boot integration tests
    └── resources/application.properties
```

Each feature module separates controllers, DTOs, services, and persistence models/repositories where applicable. MongoDB stores users, providers, bookings, and notification delivery records.