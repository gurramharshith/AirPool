# ✈️ AirPool — Smart Airport Ride Pooling Backend

A production-ready, fully implemented Spring Boot backend for grouping airport passengers into shared rides, with real-time pricing, concurrency control, and a full REST API.

---

## 📋 Table of Contents

1. [Tech Stack & Assumptions](#tech-stack--assumptions)
2. [Quick Start (Docker)](#quick-start-docker)
3. [Manual Setup (No Docker)](#manual-setup-no-docker)
4. [API Documentation](#api-documentation)
5. [Sample Test Data & cURL Examples](#sample-test-data--curl-examples)
6. [Algorithm Complexity](#algorithm-complexity)
7. [Concurrency Handling](#concurrency-handling)
8. [Database Schema & Migrations](#database-schema--migrations)
9. [Project Structure](#project-structure)
10. [Running Tests](#running-tests)
11. [Troubleshooting](#troubleshooting)

---

## Tech Stack & Assumptions

| Component        | Technology            | Version  |
|------------------|-----------------------|----------|
| Language         | Java                  | 17       |
| Framework        | Spring Boot           | 3.4.1    |
| Database         | PostgreSQL            | 15       |
| Cache            | Redis                 | 7        |
| ORM              | Spring Data JPA       | Latest   |
| API Docs         | SpringDoc OpenAPI     | 2.1.0    |
| Build Tool       | Maven                 | 3.9.2    |
| Containerization | Docker + Compose      | Latest   |

### Assumptions

- Airport context: Passengers share rides to/from a single airport hub
- Max 4 passengers per ride cab (configurable)
- Max 8 luggage units per ride (each passenger carries 0-3 units)
- Detour tolerance: Each passenger specifies their maximum extra wait in minutes
- Pricing: Flat base + distance/time rate x surge multiplier - pooling discount
- No authentication: APIs are open for demo purposes
- Phone number uniqueness: One active booking per phone number
- Speed assumption: 40 km/h average urban speed for travel time estimates

---

## Quick Start (Docker)

### Prerequisites

- Docker Desktop installed and running
- Ports 8080, 5432, 6379 free on your machine

### Step 1 — Extract & Enter Directory

```bash
cd AirPool-fixed
```

### Step 2 — Start Everything

**Windows** — double-click `start.bat` or run in terminal:
```cmd
start.bat
```

**Mac/Linux:**
```bash
docker network create airpool-network 2>/dev/null || true
docker compose up --build
```

### Step 3 — Verify Running

```bash
curl http://localhost:8080/api/v1/rides/health
```

Expected response:
```json
{"status": "UP", "service": "AirPool Ride Pooling Backend"}
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/api-docs

### Stop All Services

**Windows:** `stop.bat`

**Mac/Linux:**
```bash
docker compose down --remove-orphans
```

---

## Manual Setup (No Docker)

### Prerequisites

- Java 17+
- Maven 3.9+
- PostgreSQL 15 running locally
- Redis 7 running locally

### Step 1 — Create Database

```bash
psql -U postgres
```
```sql
CREATE USER airpool WITH PASSWORD 'airpool@123';
CREATE DATABASE airpool OWNER airpool;
GRANT ALL PRIVILEGES ON DATABASE airpool TO airpool;
\q
```

### Step 2 — Build

```bash
mvn clean package -DskipTests
```

### Step 3 — Run

```bash
java -jar target/airpool-backend-1.0.0.jar
```

Or with Maven:
```bash
mvn spring-boot:run
```

---

## API Documentation

### Swagger UI (Interactive)

http://localhost:8080/swagger-ui.html

### Postman Collection

Import `AirPool-API.postman_collection.json` into Postman.
Set the `baseUrl` variable to `http://localhost:8080`.

### Endpoints Summary

| Method | Endpoint                                   | Description           |
|--------|--------------------------------------------|-----------------------|
| GET    | `/api/v1/rides/health`                     | Health check          |
| POST   | `/api/v1/rides/request`                    | Request a ride        |
| GET    | `/api/v1/rides/{rideId}`                   | Get ride details      |
| GET    | `/api/v1/rides/status/passenger/{phone}`   | Get passenger status  |
| POST   | `/api/v1/rides/cancel/passenger/{id}`      | Cancel a passenger    |
| POST   | `/api/v1/rides/{rideId}/cancel?reason=...` | Cancel entire ride    |
| GET    | `/api/v1/rides/statistics`                 | System statistics     |

---

## Sample Test Data & cURL Examples

### Complete Demo Flow

**1. Passenger 1 requests a ride (San Francisco)**
```bash
curl -X POST http://localhost:8080/api/v1/rides/request \
  -H "Content-Type: application/json" \
  -d '{
    "phoneNumber": "14155550001",
    "name": "John Smith",
    "luggageCount": 1,
    "detourToleranceMinutes": 15,
    "pickupLocation": {"latitude": 37.7749, "longitude": -122.4194},
    "dropoffLocation": {"latitude": 37.7849, "longitude": -122.4294}
  }'
```

Response (201):
```json
{
  "passengerId": 1,
  "rideId": 1,
  "status": "CONFIRMED",
  "fare": 6.75,
  "estimatedWaitTime": 5,
  "estimatedTotalTime": 10,
  "passengerCount": 1,
  "message": "Successfully assigned to ride"
}
```

**2. Passenger 2 requests — pooled into same ride (nearby location)**
```bash
curl -X POST http://localhost:8080/api/v1/rides/request \
  -H "Content-Type: application/json" \
  -d '{
    "phoneNumber": "14155550002",
    "name": "Jane Doe",
    "luggageCount": 2,
    "detourToleranceMinutes": 20,
    "pickupLocation": {"latitude": 37.7750, "longitude": -122.4195},
    "dropoffLocation": {"latitude": 37.7851, "longitude": -122.4295}
  }'
```

**3. Passenger 3 — far away location, gets new ride**
```bash
curl -X POST http://localhost:8080/api/v1/rides/request \
  -H "Content-Type: application/json" \
  -d '{
    "phoneNumber": "14155550003",
    "name": "Bob Johnson",
    "luggageCount": 3,
    "detourToleranceMinutes": 5,
    "pickupLocation": {"latitude": 40.7128, "longitude": -74.0060},
    "dropoffLocation": {"latitude": 40.7580, "longitude": -73.9855}
  }'
```

**4. Check passenger status**
```bash
curl http://localhost:8080/api/v1/rides/status/passenger/14155550001
```

Response:
```json
{
  "passengerId": 1,
  "status": "CONFIRMED",
  "rideId": 1,
  "rideStatus": "WAITING",
  "passengerCount": 2,
  "estimatedDuration": 15,
  "fare": 6.75
}
```

**5. Get ride details**
```bash
curl http://localhost:8080/api/v1/rides/1
```

**6. Cancel a passenger**
```bash
curl -X POST http://localhost:8080/api/v1/rides/cancel/passenger/2 \
  -H "Content-Type: application/json" \
  -d '{"reason": "Flight delayed", "type": "USER_REQUEST"}'
```

Response:
```json
{"message": "Passenger cancelled successfully"}
```

**7. Get system statistics**
```bash
curl http://localhost:8080/api/v1/rides/statistics
```

Response:
```json
{
  "rides":      {"waiting": 1, "active": 0, "completed": 0},
  "passengers": {"waiting": 0, "confirmed": 1},
  "pricing":    {"averageFare": 5.75}
}
```

---

## Algorithm Complexity

### Pooling Algorithm: Graph-Based Greedy Clique

**Location:** `com.airpool.algorithm.PoolingAlgorithm`

```
Time Complexity:  O(n^2 log n)   where n = number of waiting passengers
Space Complexity: O(n^2)         for the compatibility matrix
```

#### Step-by-step breakdown

| Step | Operation                  | Complexity  | Notes                              |
|------|----------------------------|-------------|------------------------------------|
| 1    | Build compatibility matrix | O(n^2)      | All pairs checked                  |
| 2    | Sort by detour tolerance   | O(n log n)  | Strict passengers first            |
| 3    | Greedy group assignment    | O(n^2)      | One pass per passenger             |
| 4    | Route optimization         | O(k!) = O(1)| k <= 4, at most 24 permutations    |
| Total|                            | O(n^2 log n)|                                    |

#### Compatibility check — O(1) per pair

Two passengers P1 and P2 are compatible if:
```
1. luggage(P1) + luggage(P2) <= 8
2. sharedRouteTime <= directTime(P1) + P1.detourToleranceMinutes
3. sharedRouteTime <= directTime(P2) + P2.detourToleranceMinutes

Shared route: P1_pickup -> P2_pickup -> P1_dropoff -> P2_dropoff
```

#### Haversine Distance — O(1)

```
a = sin^2(deltaLat/2) + cos(lat1) * cos(lat2) * sin^2(deltaLon/2)
c = 2 * atan2(sqrt(a), sqrt(1-a))
d = 6371 * c  (km)
```

### Dynamic Pricing — O(1)

```
FinalFare = (BaseFare + Distance * $1.50/km + Duration * $0.50/min)
            * SurgeMultiplier
            - PoolingDiscount
```

| Surge condition              | Multiplier |
|------------------------------|------------|
| Peak hours (6-9 AM, 4-8 PM)  | 1.5x       |
| Off-peak                     | 1.0x       |
| Full ride occupancy bonus    | +0.5x      |

| Pool size  | Discount |
|------------|----------|
| 1 passenger| $0       |
| 2 passengers| $2      |
| 3 passengers| $4      |
| 4 passengers| $5      |

---

## Concurrency Handling

### 1. Database Transactions (@Transactional)

Every state-changing service method uses Spring's @Transactional:

```java
// RidePoolingService.java
@Transactional
public RideAssignmentDTO requestRide(RideRequestDTO request) { ... }

@Transactional
public RideAssignmentDTO assignPassengerToRide(Passenger passenger) { ... }

// CancellationService.java
@Transactional
public void cancelPassenger(Long passengerId, CancellationRequestDTO request) { ... }
```

ACID guarantees ensure:
- No two threads assign the same passenger to two different rides
- Ride capacity is never exceeded under concurrent load
- Cancellation is atomic (passenger + ride updated together or not at all)

### 2. HikariCP Connection Pool

```yaml
hikari:
  maximum-pool-size: 20
  minimum-idle: 5
  connection-timeout: 20000
```

### 3. Async Batch Pooling (@Async)

```java
@Async
@Transactional
public CompletableFuture<Map<String, Object>> performBatchPooling() { ... }
```

Batch grouping runs on a separate thread pool and does not block API request threads.

### 4. Thread Pool Configuration

```yaml
task:
  execution:
    pool:
      core-size: 10
      max-size: 20
      queue-capacity: 100
```

### 5. Concurrency Demonstrated in Tests

`PoolingAlgorithmTest.java` contains two explicit concurrency tests:

- **20 simultaneous threads** calling `groupPassengers()` — verifies no race conditions or data corruption
- **50 simultaneous threads** calling `canAddPassengerToRide()` — verifies consistent concurrent reads

---

## Database Schema & Migrations

Schema files are in `src/main/resources/db/migration/`:

### V1__initial_schema.sql — Core Tables

```sql
CREATE TABLE rides (
  id                       BIGSERIAL PRIMARY KEY,
  cab_capacity             INTEGER NOT NULL DEFAULT 4,
  total_luggage_capacity   INTEGER NOT NULL DEFAULT 8,
  current_luggage_count    INTEGER DEFAULT 0,
  status                   VARCHAR(20) NOT NULL DEFAULT 'WAITING',
  created_at               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  completed_at             TIMESTAMP,
  cancelled_at             TIMESTAMP
);

CREATE TABLE passengers (
  id                       BIGSERIAL PRIMARY KEY,
  phone_number             VARCHAR(20) NOT NULL UNIQUE,
  name                     VARCHAR(100) NOT NULL,
  luggage_count            INTEGER NOT NULL CHECK (luggage_count >= 0 AND luggage_count <= 3),
  detour_tolerance_minutes INTEGER NOT NULL CHECK (detour_tolerance_minutes > 0),
  pickup_latitude          DOUBLE PRECISION NOT NULL,
  pickup_longitude         DOUBLE PRECISION NOT NULL,
  dropoff_latitude         DOUBLE PRECISION NOT NULL,
  dropoff_longitude        DOUBLE PRECISION NOT NULL,
  status                   VARCHAR(20) NOT NULL DEFAULT 'WAITING',
  ride_id                  BIGINT REFERENCES rides(id) ON DELETE SET NULL,
  created_at               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE fares (
  id                     BIGSERIAL PRIMARY KEY,
  passenger_id           BIGINT NOT NULL REFERENCES passengers(id),
  ride_id                BIGINT NOT NULL REFERENCES rides(id),
  base_fare              DOUBLE PRECISION NOT NULL,
  distance_charge_km     DOUBLE PRECISION NOT NULL,
  duration_charge_minute DOUBLE PRECISION NOT NULL,
  surge_price_multiplier DOUBLE PRECISION DEFAULT 1.0,
  pooling_discount       DOUBLE PRECISION DEFAULT 0.0,
  total_fare             DOUBLE PRECISION NOT NULL,
  created_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cancellations (
  id           BIGSERIAL PRIMARY KEY,
  passenger_id BIGINT REFERENCES passengers(id),
  ride_id      BIGINT REFERENCES rides(id),
  type         VARCHAR(30) NOT NULL,
  reason       TEXT,
  cancelled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

**Indexes:**
- `idx_passenger_status` + `idx_passenger_created_at` — fast WAITING passenger queries
- `idx_ride_status` + `idx_rides_status_created` — fast ride filtering and sorting
- `idx_fare_passenger_id` + `idx_fare_ride_id` — join performance
- `idx_cancellation_passenger_id` — history lookup

### V2__sample_data.sql — Pre-loaded Test Data

Inserts 4 sample rides, 6 passengers, 5 fares, and 1 cancellation for instant testing.

### Schema mode

- Docker mode: JPA `ddl-auto: update` auto-creates tables on startup (Flyway disabled)
- Production: Set `spring.flyway.enabled: true` for proper versioned migrations

---

## Project Structure

```
AirPool-fixed/
├── src/
│   ├── main/java/com/airpool/
│   │   ├── AirPoolApplication.java           # Spring Boot entry point
│   │   ├── algorithm/
│   │   │   └── PoolingAlgorithm.java         # Core grouping algorithm (@Component)
│   │   ├── config/
│   │   │   ├── AsyncConfiguration.java       # @EnableAsync + @EnableScheduling
│   │   │   ├── OpenAPIConfiguration.java     # Swagger setup
│   │   │   └── RedisConfiguration.java       # Redis template
│   │   ├── controller/
│   │   │   └── RidePoolingController.java    # All REST endpoints
│   │   ├── exception/
│   │   │   ├── GlobalExceptionHandler.java   # @ControllerAdvice error handling
│   │   │   └── ...                           # Custom exception types
│   │   ├── model/
│   │   │   ├── Ride.java                     # @Entity — JPA mapped
│   │   │   ├── Passenger.java                # @Entity — @ManyToOne Ride
│   │   │   ├── Fare.java                     # @Entity
│   │   │   ├── Cancellation.java             # @Entity
│   │   │   ├── Location.java                 # Haversine utility
│   │   │   └── *DTO.java, *Status.java       # DTOs and enums
│   │   ├── pricing/
│   │   │   └── PricingEngine.java            # Dynamic pricing (@Component)
│   │   ├── repository/                       # Spring Data JPA repositories
│   │   └── service/
│   │       ├── RidePoolingService.java        # Core @Transactional service
│   │       └── CancellationService.java       # Cancellation @Transactional service
│   ├── main/resources/
│   │   ├── application.yml
│   │   └── db/migration/
│   │       ├── V1__initial_schema.sql         # Full schema with indexes
│   │       └── V2__sample_data.sql            # Pre-loaded test data
│   └── test/java/com/airpool/
│       ├── PoolingAlgorithmTest.java          # Algorithm + concurrency tests (20/50 threads)
│       └── PricingEngineTest.java             # Pricing + location tests
├── AirPool-API.postman_collection.json        # Postman collection (12 requests)
├── docker-compose.yml
├── Dockerfile
├── pom.xml
├── start.bat                                  # Windows clean-start script
├── stop.bat                                   # Windows stop script
└── README.md
```

---

## Running Tests

```bash
# All tests
mvn test

# Specific test classes
mvn test -Dtest=PoolingAlgorithmTest,PricingEngineTest

# With full output
mvn test -Dsurefire.useFile=false
```

Tests cover:
- Empty/null input edge cases
- Single and multi-passenger grouping correctness
- Luggage overflow prevention
- Fare calculation accuracy
- Haversine distance correctness (SF to NY ~4130 km verified)
- Distance symmetry and null safety
- **Concurrency: 20 threads simultaneously calling the algorithm with no errors**
- **Concurrency: 50 threads concurrently reading ride state with consistent results**

---

## Troubleshooting

### Container name conflict (most common on re-run)

```
Error: The container name "/airpool-postgres" is already in use
```

Fix — run `stop.bat` first, or manually:
```bash
docker compose down --remove-orphans
docker rm -f airpool-postgres airpool-redis airpool-backend
docker network create airpool-network 2>/dev/null || true
docker compose up --build
```

### Reset database (fresh data)

```bash
docker compose down -v
docker compose up --build
```

### Check application logs

```bash
docker logs airpool-backend --tail 100 -f
```

### Verify all containers are healthy

```bash
docker compose ps
```

All three should show `healthy` or `running`.

---

## Environment Variables Reference

| Variable                          | Default                                  | Description           |
|-----------------------------------|------------------------------------------|-----------------------|
| `SPRING_DATASOURCE_URL`           | `jdbc:postgresql://postgres:5432/airpool`| DB connection         |
| `SPRING_DATASOURCE_USERNAME`      | `airpool`                                | DB user               |
| `SPRING_DATASOURCE_PASSWORD`      | `airpool@123`                            | DB password           |
| `SPRING_DATA_REDIS_HOST`          | `redis`                                  | Redis hostname        |
| `SPRING_DATA_REDIS_PORT`          | `6379`                                   | Redis port            |
| `SPRING_JPA_HIBERNATE_DDL_AUTO`   | `update`                                 | Schema auto-manage    |
| `SPRING_FLYWAY_ENABLED`           | `false`                                  | Flyway migrations     |
| `SERVER_PORT`                     | `8080`                                   | Application port      |

---

*MIT License — AirPool Backend, February 2026*
