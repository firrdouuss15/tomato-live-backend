# Tomato Live – Order Dispatch and Live Tracking Backend

A real-time food order dispatch and rider tracking backend built using Java and Spring Boot.

## Live Application

https://tomato-live-backend-y6qe.onrender.com

## GitHub Repository

https://github.com/firrdouuss15/tomato-live-backend

## Technology Stack

- Java 25
- Spring Boot 4.2.1
- Spring Data JPA
- Spring Security and JWT
- MySQL / TiDB Cloud
- RabbitMQ
- Server-Sent Events (SSE)
- Maven
- Docker
- Render

## Features

### Order Management
- Create and retrieve food orders.
- Update order status.
- Idempotency key support.

### Authentication
- User registration and login.
- JWT authentication.
- Role-based authorization.

### Asynchronous Dispatch
- RabbitMQ message queue.
- Background rider assignment.
- Retry mechanism.
- Database locking to prevent duplicate assignments.

### Rider Management
- Rider registration and availability.
- Rider capacity management.
- Rider assignment tracking.

### Location Tracking
- Rider GPS location ingestion.
- Latest location retrieval.
- Location history.
- Customer location updates.

### ETA and Live Tracking
- Distance calculation.
- Estimated delivery time.
- Live customer updates using SSE.
- ETA update events when rider location changes.

## Architecture

1. Customer creates an order.
2. Order status changes to PLACED.
3. Dispatch event is published.
4. RabbitMQ delivers the event to the background worker.
5. Worker assigns an eligible rider.
6. Rider location updates are stored.
7. ETA is recalculated.
8. SSE sends live ETA updates to customers.

## Important API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register |
| POST | `/api/auth/login` | Login |
| POST | `/api/orders` | Create order |
| GET | `/api/orders` | Get orders |
| GET | `/api/orders/{id}` | Get order |
| PATCH | `/api/orders/{id}/status` | Update status |
| POST | `/api/admin/riders` | Create rider |
| POST | `/api/riders/{riderId}/locations` | Rider location |
| GET | `/api/riders/{riderId}/locations/latest` | Latest location |
| PUT | `/api/customers/{customerId}/location` | Customer location |
| GET | `/api/orders/{orderId}/eta` | Calculate ETA |
| GET | `/api/orders/{orderId}/tracking/live` | Live tracking |

Protected endpoints require JWT Bearer authentication.

## Configuration

Set these environment variables before running:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `RABBITMQ_HOST`
- `RABBITMQ_PORT`
- `RABBITMQ_USERNAME`
- `RABBITMQ_PASSWORD`
- `RABBITMQ_VIRTUAL_HOST`
- `RABBITMQ_SSL_ENABLED`

Never commit real credentials or secrets.

## Run Locally

Clone the repository:

```bash
git clone https://github.com/firrdouuss15/tomato-live-backend.git
cd tomato-live-backend
```

Run automated tests on Windows:

```powershell
.\mvnw.cmd test
```

Run the application:

```powershell
.\mvnw.cmd spring-boot:run
```

Default local URL:

`http://localhost:8080`

## Testing

Automated test results:

- Tests run: 92
- Failures: 0
- Errors: 0
- Skipped: 0

Build result: **BUILD SUCCESS**

Live API verification includes order creation, authentication, rider dispatch, rider location ingestion, ETA calculation and SSE live ETA updates.

## Deployment

- Hosting: Render
- Database: TiDB Cloud
- Message Broker: CloudAMQP
- Source Control: GitHub
- Deployment: Docker

## Author

Shaik Mohamed Firrdouuss

GitHub: https://github.com/firrdouuss15