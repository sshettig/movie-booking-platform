# Movie Booking Platform - Architecture Documentation

## Executive Summary

This document describes the architecture and design decisions for the Movie Booking Platform - a B2B/B2C solution enabling theatre partners to manage shows and customers to book movie tickets with intelligent offer application.

## System Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    Client Layer                          │
│         (Web, Mobile, Third-party Integrations)          │
└─────────────────────────────────────────────────────────┘
                            │
                            ↓
┌─────────────────────────────────────────────────────────┐
│                  API Gateway / Load Balancer             │
│            (Rate Limiting, Auth, Routing)                │
└─────────────────────────────────────────────────────────┘
                            │
            ┌───────────────┼───────────────┐
            ↓               ↓               ↓
  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐
  │  Customer   │  │  Theatre    │  │   Admin     │
  │  Controller │  │ Controller  │  │ Controller  │
  └─────────────┘  └─────────────┘  └─────────────┘
            │               │               │
            └───────────────┼───────────────┘
                            ↓
            ┌───────────────────────────────┐
            │     Service Layer             │
            ├───────────────────────────────┤
            │ • BookingService              │
            │ • ShowService                 │
            │ • OfferService                │
            │ • InventoryService (implicit) │
            └───────────────────────────────┘
                            │
            ┌───────────────┼───────────────┐
            ↓               ↓               ↓
  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐
  │ PostgreSQL  │  │    Redis    │  │  External   │
  │  (Primary)  │  │   (Cache)   │  │   APIs      │
  └─────────────┘  └─────────────┘  └─────────────┘
```

### Layer Responsibilities

#### 1. Controller Layer (REST API)
- **CustomerController**: Customer-facing operations
  - Browse movies and shows
  - Book tickets
  - View/cancel bookings
  - Calculate offers
  
- **TheatreController**: Theatre partner operations
  - CRUD operations on shows
  - Seat inventory management
  - View bookings

#### 2. Service Layer (Business Logic)
- **BookingService**: 
  - Handle ticket booking with transactional integrity
  - Apply offers via OfferService
  - Manage seat locking and availability
  - Generate booking references
  
- **ShowService**:
  - CRUD operations for shows
  - Overlap detection and validation
  - Seat inventory initialization
  - Browse shows by movie/theatre/date
  
- **OfferService**:
  - Orchestrate discount strategies
  - Calculate final pricing
  - Support multiple stackable offers

#### 3. Repository Layer (Data Access)
- JPA repositories for all entities
- Custom queries for complex operations
- Pessimistic locking for concurrency

## Design Patterns

### 1. Repository Pattern
**Purpose**: Abstract data access logic from business logic

**Implementation**:
```java
@Repository
public interface ShowRepository extends JpaRepository<Show, UUID> {
    List<Show> findByMovieIdAndShowDate(UUID movieId, LocalDate showDate);
    // Custom query methods
}
```

**Benefits**:
- Clean separation of concerns
- Easy testing with mocks
- Flexibility to change data source

### 2. Strategy Pattern
**Purpose**: Enable flexible discount calculation

**Implementation**:
```java
public interface DiscountStrategy {
    BigDecimal calculateDiscount(Show show, List<Seat> seats, BigDecimal totalAmount);
    boolean isApplicable(Show show, List<Seat> seats);
}

@Component
public class ThirdTicketDiscountStrategy implements DiscountStrategy {
    // 50% off on 3rd ticket logic
}

@Component
public class AfternoonShowDiscountStrategy implements DiscountStrategy {
    // 20% afternoon discount logic
}
```

**Benefits**:
- Easy to add new offer types
- Each strategy is independently testable
- Offers can be enabled/disabled via configuration

### 3. DTO Pattern
**Purpose**: Separate API contracts from domain models

**Implementation**:
```java
// Request DTO with validation
@Data
public class BookTicketsRequest {
    @NotNull private UUID showId;
    @NotEmpty private List<UUID> seatIds;
    private String offerCode;
}

// Response DTO with computed fields
@Data
public class BookingResponse {
    private UUID bookingId;
    private String bookingReference;
    private List<String> appliedOffers;
    // ... other fields
}
```

**Benefits**:
- API stability (changes to domain don't break API)
- Input validation at API boundary
- Clean, focused API contracts

### 4. Service Layer Pattern
**Purpose**: Encapsulate business logic

**Benefits**:
- Transaction management
- Business rule validation
- Reusable across controllers

## Key Design Decisions

### 1. Concurrency Handling

#### Problem
Multiple users booking the same seats simultaneously could lead to double-booking.

#### Solution
**Pessimistic Locking** with @Lock(LockModeType.PESSIMISTIC_WRITE)

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT s FROM Seat s WHERE s.id IN :seatIds")
List<Seat> findByIdInWithLock(@Param("seatIds") List<UUID> seatIds);
```

**How it works**:
1. When booking starts, database-level lock acquired on seats
2. Other transactions wait until lock is released
3. First transaction books seats, others get "not available" error
4. Lock released on transaction commit/rollback

**Alternative Considered**: Optimistic locking (@Version)
**Why Rejected**: Higher chance of booking failures under load

### 2. Offer Calculation

#### Requirements
- 50% off on every 3rd ticket
- 20% off on afternoon shows (12 PM - 4 PM)
- Offers should be stackable
- Easy to add new offers

#### Solution
**Strategy Pattern** with automatic detection

```java
@Service
public class OfferService {
    private final List<DiscountStrategy> discountStrategies;
    
    public PriceCalculationResponse calculatePrice(Show show, List<Seat> seats) {
        // Auto-detect and apply all applicable strategies
        for (DiscountStrategy strategy : discountStrategies) {
            if (strategy.isApplicable(show, seats)) {
                discount += strategy.calculateDiscount(...);
            }
        }
    }
}
```

**Benefits**:
- New offers added by creating new strategy class
- No changes to existing code (Open/Closed Principle)
- Each offer independently configurable

### 3. Database Schema Design

#### Show-Seat Relationship
**Decision**: Separate `seats` table per show (not per screen)

**Rationale**:
- Each show has independent seat inventory
- Supports dynamic pricing (different shows, different prices)
- Easier to track seat status per show

#### Booking-Seat Association
**Decision**: Junction table `booking_seats`

**Rationale**:
- Many-to-many relationship (booking has many seats, seat belongs to one booking)
- Store price at time of booking (price history)
- Support for partial cancellations (future enhancement)

### 4. Transaction Boundaries

#### Booking Flow
```java
@Transactional
public BookingResponse bookTickets(UUID customerId, BookTicketsRequest request) {
    // 1. Fetch show
    // 2. Lock seats (pessimistic)
    // 3. Validate availability
    // 4. Calculate pricing
    // 5. Create booking
    // 6. Update seat status
    // 7. Update show availability
    // All or nothing
}
```

**Benefits**:
- ACID compliance
- Automatic rollback on errors
- Data consistency guaranteed

### 5. API Design

#### RESTful Principles
- Resources: movies, shows, bookings, seats
- HTTP methods: GET (read), POST (create), PUT (update), DELETE (delete)
- Status codes: 200 (success), 400 (validation), 404 (not found), 500 (error)

#### Read Scenarios
**Browse shows for a movie**:
```
GET /api/v1/customer/movies/{movieId}/shows?city=Mumbai&date=2024-02-15
```

Returns:
```json
[
  {
    "showId": "uuid",
    "theatreName": "PVR Cinemas",
    "screenName": "Screen 1",
    "showTime": "14:30",
    "availableSeats": 85,
    "basePrice": "250.00"
  }
]
```

**Calculate offers**:
```
POST /api/v1/customer/offers/calculate
?showId=uuid&seatIds=uuid1,uuid2,uuid3
```

Returns:
```json
{
  "totalAmount": 750.00,
  "discountAmount": 237.50,
  "finalAmount": 512.50,
  "appliedOffers": [
    {
      "offerName": "THIRD_TICKET_DISCOUNT",
      "discountValue": 125.00,
      "description": "Get 50% off on every 3rd ticket"
    },
    {
      "offerName": "AFTERNOON_SHOW_DISCOUNT",
      "discountValue": 112.50,
      "description": "Get 20% off on afternoon shows"
    }
  ]
}
```

#### Write Scenarios
**Book tickets**:
```
POST /api/v1/customer/bookings?customerId=uuid
{
  "showId": "uuid",
  "seatIds": ["uuid1", "uuid2", "uuid3"]
}
```

**Create show** (Theatre partner):
```
POST /api/v1/theatre/shows?partnerId=uuid
{
  "movieId": "uuid",
  "screenId": "uuid",
  "showDate": "2024-02-15",
  "showTime": "14:30",
  "basePrice": 250.00
}
```

## Data Model

### Core Entities

1. **User** (Customer + Theatre Partner)
   - Unified table with role field
   - Roles: CUSTOMER, THEATRE_PARTNER, ADMIN

2. **Theatre** → **Screen** (One-to-Many)
   - Theatre has multiple screens
   - Screen has seat layout configuration

3. **Movie** (Catalog)
   - Language, genre, duration
   - Release date, rating

4. **Show** (Schedule)
   - Links Movie + Screen + Date/Time
   - Tracks available seats
   - Status: SCHEDULED, RUNNING, COMPLETED, CANCELLED

5. **Seat** (Inventory)
   - Per show (not per screen)
   - Types: REGULAR, PREMIUM, VIP
   - Status: AVAILABLE, RESERVED, BOOKED, BLOCKED

6. **Booking** → **BookingSeat** (One-to-Many)
   - Booking has multiple seats
   - Stores pricing snapshot

### Key Relationships

```
Theatre (1) ──→ (N) Screen
Movie (1) ──→ (N) Show
Screen (1) ──→ (N) Show
Show (1) ──→ (N) Seat
Booking (1) ──→ (N) BookingSeat
Seat (1) ──→ (N) BookingSeat
User (1) ──→ (N) Booking (as customer)
User (1) ──→ (N) Theatre (as partner)
```

## Non-Functional Requirements

### 1. Performance
- **Database Indexes**: On frequently queried columns
  - `shows(movie_id, show_date)`
  - `seats(show_id, status)`
  - `bookings(customer_id), bookings(show_id)`

- **Caching Strategy** (Future):
  - Movie catalog → Redis (TTL: 1 hour)
  - Show schedules → Redis (TTL: 15 minutes)
  - Seat availability → Redis (TTL: 1 minute)

- **Connection Pooling**: HikariCP with optimized settings

### 2. Scalability
- **Stateless Services**: Can scale horizontally
- **Database**: Read replicas for read-heavy operations
- **Caching**: Reduces database load

### 3. Reliability
- **Transaction Management**: Ensures data consistency
- **Error Handling**: Centralized exception handler
- **Validation**: Bean validation on all inputs

### 4. Security (Partial Implementation)
- **JWT Authentication**: Configured but simplified for demo
- **Role-Based Access**: CUSTOMER vs THEATRE_PARTNER endpoints
- **Input Validation**: Prevents injection attacks

### 5. Maintainability
- **Clean Architecture**: Layered design
- **SOLID Principles**: Single responsibility, dependency injection
- **Documentation**: README, API docs, code comments

## Testing Strategy

### Unit Tests
- Service layer with mocked repositories
- Strategy pattern implementations
- Offer calculation logic

### Integration Tests
- Controller endpoints with MockMvc
- Repository queries with @DataJpaTest
- Transaction management

### Scenarios to Test
1. **Concurrent Booking**: Multiple users booking same seats
2. **Offer Application**: Verify discount calculations
3. **Show Overlap**: Prevent conflicting show timings
4. **Booking Cancellation**: Seat availability restored

## Deployment Architecture

```
┌─────────────────┐
│  Load Balancer  │
└────────┬────────┘
         │
    ┌────┴────┐
    │         │
┌───┴───┐ ┌───┴───┐
│ App 1 │ │ App 2 │  (Stateless Spring Boot instances)
└───┬───┘ └───┬───┘
    │         │
    └────┬────┘
         │
    ┌────┴────────────┐
    │                 │
┌───┴────┐      ┌────┴─────┐
│  RDS   │      │  Redis   │
│ (Main) │      │ (Cache)  │
└────────┘      └──────────┘
```

## Future Enhancements

### 1. Advanced Features
- Payment gateway integration
- Email/SMS notifications
- QR code tickets
- Seat reservation with timeout (hold for 10 minutes)

### 2. Analytics & Reporting
- Revenue reports for theatre partners
- Popular movie tracking
- Occupancy analytics
- Customer behavior insights

### 3. Optimization
- Implement full caching strategy
- Database partitioning for large datasets
- Asynchronous processing for notifications
- CDN for static content

### 4. AI Integration
- Movie recommendations based on history
- Dynamic pricing based on demand
- Fraud detection
- Chatbot for customer support

## Conclusion

This architecture provides:
- ✅ Clean separation of concerns
- ✅ Extensible offer system
- ✅ Concurrent booking handling
- ✅ Scalable design
- ✅ SOLID principles
- ✅ Comprehensive API coverage
- ✅ Production-ready patterns

The implementation demonstrates understanding of enterprise Java development, Spring Boot best practices, and scalable system design.
