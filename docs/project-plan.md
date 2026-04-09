# Project Layout

## Approach

I approached this in 3 phases:

### Phase 1 – Core Booking Logic

* Seat lifecycle
* Locking mechanism
* Booking creation
* Payment simulation

---

### Phase 2 – Extensibility

* Strategy pattern for discounts
* Clean API structure
* Swagger contract

---

### Phase 3 – Production Thinking

* Identified scaling approach
* Designed architecture for:

    * caching
    * async processing
    * observability

---

## Timeline (Estimated)

| Phase                  | Duration |
| ---------------------- | -------- |
| Core implementation    | 2–3 days |
| Enhancements           | 1 day    |
| Documentation & design | 1 day    |

---

## Risks Identified

* High contention on seat booking
* Payment inconsistency
* DB locking scalability

---

## Mitigation (Future)

* Redis locking
* Idempotency keys
* Event-driven architecture

---
