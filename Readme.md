# Booking Platform – Domain Exercise

## Overview

This project is a simplified implementation of a **movie ticket booking platform**, focused primarily on solving the most critical real-world problem:

👉 **Preventing double booking under concurrent user traffic**

Along with that, I also explored:

* extensible discount handling
* clean API design
* a scalable architecture direction (for future evolution)

This solution is intentionally **kept simple in implementation**, while clearly outlining how it can evolve into a production-grade system.

---

## Key Functionalities Implemented

### Browse Shows

* Filter by:

  * city
  * movie
  * date

> Note: Language/genre filters are not implemented but can be easily added at the entity level.

---

### Book Tickets

* Select seats for a show
* Seats are temporarily locked before payment
* Booking created in `PENDING_PAYMENT`

---

### Confirm / Cancel Booking

* On payment success → seats marked as `BOOKED`
* On failure → seats released back to `AVAILABLE`

---

### Theatre Management

* Create shows
* Update seat pricing

---

## Core Design Focus

### 1. Seat Lifecycle Management

Each seat follows a strict lifecycle:

```
AVAILABLE → LOCKED → BOOKED
```

* `LOCKED` state prevents concurrent booking
* Locks expire after a fixed duration

---

### 2. Concurrency Handling

Used **pessimistic locking (SELECT FOR UPDATE)** to ensure:

* No two users can book the same seat
* Strong consistency over high throughput

> Decision taken to prioritize correctness over performance for this assignment.

---

### 3. Discount Handling (Strategy Pattern)

Implemented using **Strategy Pattern**:

* Third ticket → 50% discount
* Afternoon show → 20% discount

Benefits:

* Easy to extend
* Avoids large conditional logic
* Keeps business rules modular

---

## What I Intentionally Kept Simple

To stay focused on core logic:

* Single service (no microservices)
* DB-based locking instead of Redis
* Simulated payment flow
* No authentication/authorization

---

## Production-Ready Evolution (Design Direction)

If this system were to scale:

### Architecture Changes

* Introduce **API Gateway**
* Split into services:

  * Booking Service
  * Payment Service
  * Inventory Service

---

### Concurrency & Performance

* Replace DB locking with **Redis distributed locking**
* Add caching for show browsing

---

### Event-Driven Design

* Use **Kafka** for:

  * payment events
  * notifications
  * analytics

---

### Reliability

* Idempotent payment handling
* Retry + reconciliation jobs
* Circuit breakers for external services

---

### Security

* JWT-based authentication
* Input validation
* Rate limiting

---

### Observability

* Metrics (Prometheus)
* Dashboards (Grafana)
* Structured logging

---

## Known Gaps / Future Improvements

* No language/genre filtering
* No seat category (Gold/Silver etc.)
* No user/customer entity
* No real payment gateway integration
* No distributed locking

---

## How to Run

### Using Docker

```bash
docker compose up -d
```

---

### Run Application

```bash
mvn spring-boot:run
```

---

## APIs

Swagger contract available under:

```
src/main/resources/swagger
```

---

## Final Thought

This project focuses on **getting the hardest part right first (booking correctness)**
and then clearly outlining how the system can evolve into a **scalable, production-ready architecture**.

---
