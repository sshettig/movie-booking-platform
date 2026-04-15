# Movie Booking Platform

A comprehensive B2B/B2C movie ticket booking platform built with Java and Spring Boot.

## Overview

This platform enables:
- **Theatre Partners (B2B)**: Onboard theatres, manage shows, and track bookings
- **Customers (B2C)**: Browse movies, view show timings, and book tickets with offers

## Features

### For Customers
- Browse movies by city, language, and genre
- View theatres showing a movie with show timings
- Check available seats for shows
- Book tickets with seat selection
- Automatic offer application:
  - 50% off on every 3rd ticket
  - 20% off on afternoon shows (12 PM - 4 PM)
- View and cancel bookings

### For Theatre Partners
- Create, update, and delete shows
- Manage seat inventory
- View bookings for their shows
- Prevent scheduling conflicts

## Technology Stack

- **Language**: Java 17
- **Framework**: Spring Boot 3.2.1
- **Database**: PostgreSQL (with H2 for testing)
- **Caching**: Redis
- **Security**: Spring Security with JWT
- **API Documentation**: OpenAPI 3.0 (Swagger)
- **Build Tool**: Maven

## Architecture Highlights

### Design Patterns
- **Repository Pattern**: Data access abstraction
- **Service Layer Pattern**: Business logic separation
- **Strategy Pattern**: Discount calculation (50% 3rd ticket, 20% afternoon)
- **DTO Pattern**: Clean API contracts
- **Factory Pattern**: Entity creation

### Key Features
- **Pessimistic Locking**: Prevents double booking with concurrent requests
- **Transaction Management**: ACID compliance for bookings
- **Validation**: Bean validation on all requests
- **Exception Handling**: Centralized error handling
- **API Documentation**: Auto-generated Swagger UI

## Project Structure

```
src/main/java/com/xyz/moviebooking/
├── model/              # JPA entities
├── repository/         # Data access layer
├── service/            # Business logic
│   └── strategy/       # Discount strategies
├── controller/         # REST API endpoints
├── dto/                # Request/Response DTOs
│   ├── request/
│   └── response/
├── exception/          # Custom exceptions
└── config/             # Configuration classes

src/main/resources/
├── application.yml     # Application configuration
└── db/
    ├── schema.sql      # Database schema
    └── sample-data.sql # Sample data
```

## Getting Started

### Prerequisites
- Java 17 or higher
- PostgreSQL 12+
- Redis 6+
- Maven 3.8+

### Database Setup

1. Create PostgreSQL database:
```sql
CREATE DATABASE moviebooking;
```

2. Run schema:
```bash
psql -U postgres -d moviebooking -f src/main/resources/db/schema.sql
```

3. (Optional) Load sample data:
```bash
psql -U postgres -d moviebooking -f src/main/resources/db/sample-data.sql
```

### Application Configuration

Update `src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/moviebooking
    username: your_username
    password: your_password
```

### Build and Run

```bash
# Build the project
mvn clean install

# Run the application
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

### API Documentation

Once running, access Swagger UI at:
```
http://localhost:8080/swagger-ui.html
```

## API Endpoints

### Customer APIs

#### Browse Movies
```http
GET /api/v1/customer/movies?city=Mumbai&language=Hindi&genre=Action
```

#### Get Shows for Movie (Read Scenario 1)
```http
GET /api/v1/customer/movies/{movieId}/shows?city=Mumbai&date=2024-02-15
```

Response includes theatre name, location, screen, timing, and available seats.

#### Calculate Offers (Read Scenario 2)
```http
POST /api/v1/customer/offers/calculate?showId={showId}&seatIds={id1,id2,id3}
```

Returns pricing with applied offers (3rd ticket discount, afternoon discount).

#### Book Tickets (Write Scenario 1)
```http
POST /api/v1/customer/bookings?customerId={customerId}
Content-Type: application/json

{
  "showId": "uuid",
  "seatIds": ["uuid1", "uuid2", "uuid3"],
  "offerCode": "optional"
}
```

### Theatre Partner APIs

#### Create Show (Write Scenario 2)
```http
POST /api/v1/theatre/shows?partnerId={partnerId}
Content-Type: application/json

{
  "movieId": "uuid",
  "screenId": "uuid",
  "showDate": "2024-02-15",
  "showTime": "14:30",
  "basePrice": 250.00
}
```

#### Update Show
```http
PUT /api/v1/theatre/shows/{showId}?partnerId={partnerId}
```

#### Delete Show
```http
DELETE /api/v1/theatre/shows/{showId}?partnerId={partnerId}
```

#### Update Seat Inventory (Write Scenario 3)
```http
PUT /api/v1/theatre/shows/{showId}/seats?seatIds={id1,id2}&status=BLOCKED
```

## Offer Implementation

### Platform Offers

#### 1. Third Ticket Discount (50% off)
- Automatically applied when booking 3+ tickets
- Discount on every 3rd ticket (sorted by price descending)
- Example: Book 5 tickets → 3rd and 5th ticket get 50% off

#### 2. Afternoon Show Discount (20% off)
- Automatically applied for shows between 12 PM - 4 PM
- Applies to total booking amount
- Can be combined with other offers

### Implementation Details
- Uses **Strategy Pattern** for extensibility
- Each offer is a separate strategy implementing `DiscountStrategy`
- New offers can be added by creating new strategy classes
- Offers are automatically detected and applied during booking

## Database Schema

Key tables:
- `users` - Customer and theatre partner accounts
- `theatres` - Theatre information
- `screens` - Screens within theatres
- `movies` - Movie catalog
- `shows` - Show schedules
- `seats` - Seat inventory per show
- `bookings` - Customer bookings
- `booking_seats` - Booking-seat associations
- `offers` - Dynamic offer configurations

See `src/main/resources/db/schema.sql` for complete schema.

## Testing

### Unit Tests
```bash
mvn test
```

### With Test Data
The application includes sample data in `sample-data.sql` for testing:
- 2 Users (1 customer, 1 theatre partner)
- 2 Theatres in Mumbai
- 3 Screens
- 3 Movies

## Sample Use Cases

### Use Case 1: Browse and Book
1. Customer browses movies in Mumbai
2. Selects "The Great Adventure"
3. Views show timings across theatres
4. Selects 3:00 PM show at PVR Cinemas
5. Books 3 seats (gets 50% off on 3rd ticket + 20% afternoon discount)
6. Receives booking confirmation

### Use Case 2: Theatre Partner Adds Show
1. Partner logs in
2. Creates show for Screen 1
3. Sets movie, date, time, and base price
4. System validates no time conflicts
5. System initializes 100 seats automatically
6. Show is live for booking

## Non-Functional Features

### Concurrency Handling
- Pessimistic locking on seat reservation
- Prevents double booking under high load
- Transaction isolation level ensures consistency

### Performance
- Redis caching for movie catalog
- Database indexes on frequently queried columns
- Connection pooling with HikariCP

### Security
- JWT-based authentication (configured, not fully implemented)
- Role-based access control (CUSTOMER, THEATRE_PARTNER, ADMIN)
- Input validation on all endpoints

## Future Enhancements

- Payment gateway integration
- Email/SMS notifications
- Mobile app integration
- Advanced analytics for theatre partners
- Dynamic pricing based on demand
- Social media integration
- Reviews and ratings

## License

This project is for demonstration purposes only.

## Contact

For questions or support, contact: support@xyz.com
