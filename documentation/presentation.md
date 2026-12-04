# Product Management Microservices POC – Project Presentation

## 1. Project Introduction

**Project Name:** Product Management Microservices POC

**Objective:** Build a scalable e-commerce backend application using Spring Boot and Spring Cloud microservices.

The application supports product management, user authentication, order processing, and inventory management.

The main objective is to demonstrate microservices architecture, independent service responsibilities, service communication, security, fault tolerance, centralized configuration, and distributed tracing.

## 2. Business Problem

In a traditional monolithic application, product management, user management, and order processing are often implemented within a single application.

As the application grows, this can make independent development, deployment, maintenance, and scaling more difficult.

This project addresses these concerns by separating business capabilities into independent microservices.

Each service has its own responsibilities and database.

## 3. Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Java 21 |
| Framework | Spring Boot 3.5.7 |
| Microservices | Spring Cloud 2025.0.0 |
| API Development | Spring Web / REST |
| Persistence | Spring Data JPA, Hibernate |
| Database | MySQL |
| Service Discovery | Netflix Eureka |
| API Gateway | Spring Cloud Gateway |
| Centralized Configuration | Spring Cloud Config |
| Inter-service Communication | OpenFeign |
| Authentication | Spring Security, JWT |
| Fault Tolerance | Resilience4j |
| Monitoring | Spring Boot Actuator, Micrometer |
| Distributed Tracing | Micrometer Tracing, Brave, Zipkin |
| API Documentation | Springdoc OpenAPI / Swagger |
| Build Tool | Maven |
| Testing | JUnit 5, Mockito, Spring Boot Test, H2 |
| Code Coverage | JaCoCo |

## 4. System Architecture

The application follows a microservices architecture.

### Architecture Overview

```mermaid
flowchart TD
    Client[Client / Postman]
    Gateway[API Gateway :8080]

    Eureka[Eureka Server :8761]
    Config[Config Server :8888]
    Zipkin[Zipkin :9411]

    Product[Product Service :8081]
    Order[Order Service :8082]
    User[User Service :8083]

    ProductDB[(Product DB)]
    OrderDB[(Order DB)]
    UserDB[(User DB)]

    Client --> Gateway

    Gateway --> Product
    Gateway --> Order
    Gateway --> User

    Order -->|OpenFeign| Product

    Product --> ProductDB
    Order --> OrderDB
    User --> UserDB

    Product --> Eureka
    Order --> Eureka
    User --> Eureka
    Gateway --> Eureka

    Gateway --> Config
    Product --> Config
    Order --> Config
    User --> Config

    Gateway --> Zipkin
    Product --> Zipkin
    Order --> Zipkin
    User --> Zipkin
```

### Main Components

**API Gateway**
- Provides a single entry point for external API requests.
- Routes requests to the appropriate microservice.
- Applies JWT authentication and authorization rules.

**Eureka Server**
- Maintains the registry of available microservices.
- Allows services to discover one another without hardcoding service instance addresses.

**Config Server**
- Provides centralized configuration.
- Reads configuration from a separate Git-backed configuration repository.

**Zipkin**
- Collects distributed tracing information.
- Helps trace requests across multiple microservices.

## 5. Business Microservices

### Product Service

**Port:** 8081

Responsibilities:
- Create and manage products.
- Retrieve products by ID and category.
- Support pagination, sorting, and search.
- Manage product inventory.
- Reserve and release stock during order processing.

Database: `product_db`

Main table: `products`

### Order Service

**Port:** 8082

Responsibilities:
- Create customer orders.
- Retrieve orders belonging to the authenticated customer.
- Retrieve orders by ID and order number.
- Update order status for authorized administrators.
- Communicate with Product Service to validate products and manage stock.

Database: `order_db`

Main tables:
- `orders`
- `order_items`

### User Service

**Port:** 8083

Responsibilities:
- Register users.
- Authenticate users.
- Generate JWT access tokens.
- Retrieve the current user's profile.
- Support role-based access control.

Database: `user_db`

Main tables:
- `users`
- `roles`
- `user_roles`

## 6. Service Communication

The API Gateway handles external communication.

Order Service communicates with Product Service using Spring Cloud OpenFeign.

### Order Creation Flow

1. A customer logs in and receives a JWT token.
2. The customer sends an order creation request through the API Gateway.
3. The Gateway authenticates the request and routes it to Order Service.
4. Order Service identifies the authenticated customer.
5. Order Service validates the requested product information through Product Service.
6. Product Service checks product availability and stock.
7. Order Service requests stock reservation.
8. Order Service creates the order and its item records.
9. The order response is returned to the customer.

### Inventory Management

Product Service performs inventory reservation using an atomic database update that checks available stock before decrementing it.

If order creation fails after inventory has been reserved, Order Service attempts to release the previously reserved stock.

This is a compensating operation rather than a distributed database transaction.

## 7. Database Architecture

The project follows the database-per-service approach.

| Service | Database |
|---|---|
| Product Service | product_db |
| Order Service | order_db |
| User Service | user_db |

Benefits:
- Each service owns its data.
- Services do not directly access another service's database.
- Business services remain loosely coupled.
- Database changes can be managed independently.

Order Service stores product IDs and product details such as name and price as snapshots in order items.

There is no cross-service foreign key between Order Service and Product Service databases.

## 8. Security Implementation

The project uses Spring Security and JWT authentication.

### JWT Authentication

- Users register and log in through User Service.
- Successful login generates a JWT access token.
- Clients send the token using the Bearer authentication scheme.
- Protected endpoints validate the token.

### Role-Based Authorization

Two application roles are supported:

| Role | Access |
|---|---|
| USER | Authenticated user operations and own orders |
| ADMIN | Product management, user listing, and order status updates |

### Internal Service Security

Order Service communicates with protected internal Product Service endpoints using an internal API key.

The internal API key is sent through the `X-Internal-API-Key` header.

This separates internal service authentication from customer JWT authentication.

## 9. Fault Tolerance

Resilience4j is used to improve communication reliability between Order Service and Product Service.

### Circuit Breaker

The circuit breaker monitors failures during Product Service read operations.

Configured behavior:
- Count-based sliding window of 10 calls.
- Minimum 5 calls before evaluating failure rate.
- 50% failure-rate threshold.
- 10-second open-state wait duration.
- 3 permitted calls in half-open state.

The circuit breaker helps prevent repeated calls to an unhealthy downstream service.

### Retry

Retry is configured for selected Product Service read failures.

Configured behavior:
- Maximum 3 attempts.
- 500 milliseconds wait duration.
- Retries selected server-side and transient communication failures.
- Does not retry product-not-found and bad-request responses.

Inventory reservation and release operations are not configured for automatic retries because repeating these operations could affect stock correctness.

## 10. Monitoring and Distributed Tracing

The application uses Spring Boot Actuator and Micrometer for operational monitoring.

Exposed monitoring endpoints include:
- Health
- Info
- Metrics
- Prometheus

Micrometer Tracing with Brave and Zipkin provides distributed request tracing.

This helps identify how a request travels through the Gateway and downstream services.

Zipkin dashboard:

```text
http://localhost:9411
```

## 11. Testing and Code Coverage

The project includes unit and integration tests.

Testing technologies:
- JUnit 5
- Mockito
- Spring Boot Test
- H2 in-memory database
- JaCoCo

The tests cover important service and repository behavior.

The latest verified Maven reactor build completed successfully across all seven Maven modules using:

```bash
mvn clean verify
```

The build includes compilation, tests, and JaCoCo coverage report generation.

## 12. Service Ports

| Component | Port |
|---|---:|
| API Gateway | 8080 |
| Product Service | 8081 |
| Order Service | 8082 |
| User Service | 8083 |
| Eureka Server | 8761 |
| Config Server | 8888 |
| MySQL | 3306 |
| Zipkin | 9411 |

## 13. Live Demonstration Flow

The following sequence can be used to demonstrate the application.

### Step 1: Start Infrastructure

Start the following components:
1. MySQL
2. Eureka Server
3. Config Server
4. Zipkin
5. API Gateway

### Step 2: Start Business Services

Start:
1. Product Service
2. User Service
3. Order Service

Verify service registration in the Eureka dashboard:

```text
http://localhost:8761
```

### Step 3: Register and Authenticate a User

Use Postman:

```http
POST /api/users/register
POST /api/users/login
```

Show the generated JWT access token.

### Step 4: Demonstrate Product Management

Use an ADMIN token to:
- Create a product.
- Retrieve all products.
- Retrieve a product by ID.
- Retrieve products by category.
- Demonstrate pagination.
- Update a product.
- Demonstrate soft deletion.

### Step 5: Demonstrate Order Processing

Use an authenticated user token to:
- Create an order.
- Retrieve the customer's orders.
- Retrieve an order by ID.
- Retrieve an order by order number.

Show how Order Service communicates with Product Service through OpenFeign.

### Step 6: Demonstrate Authorization

Show that:
- Public endpoints can be accessed without authentication.
- Protected endpoints require a valid JWT.
- ADMIN-only operations reject users without the required role.
- Users cannot access another customer's orders.

### Step 7: Demonstrate Fault Tolerance

Explain the Resilience4j circuit breaker and retry configuration.

If time permits, demonstrate downstream failure handling in a controlled local test environment.

### Step 8: Demonstrate Monitoring and Tracing

Open the Actuator health endpoints and Zipkin dashboard.

Show how distributed tracing helps follow a request across services.

## 14. Key Project Highlights

- Independent Spring Boot microservices.
- Centralized configuration through Spring Cloud Config.
- Service discovery using Eureka.
- Centralized API routing using Spring Cloud Gateway.
- Inter-service communication using OpenFeign.
- Separate MySQL databases for business services.
- JWT authentication and role-based authorization.
- Internal API-key authentication for service communication.
- Inventory reservation and