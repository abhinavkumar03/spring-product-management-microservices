# System Architecture

## 1. Overview

The Product Management System is a Spring Boot microservices-based application designed to manage products, users, and orders.

The application is divided into three independent business services:

- **Product Service** – manages the product catalog and inventory.
- **Order Service** – handles order creation, retrieval, and status management.
- **User Service** – manages user registration, authentication, and profiles.

Spring Cloud components provide service discovery, centralized configuration, and API routing. Each business service maintains its own database.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.5.7 |
| Microservices | Spring Cloud 2025.0.0 |
| API Gateway | Spring Cloud Gateway |
| Service Discovery | Netflix Eureka |
| Centralized Configuration | Spring Cloud Config Server |
| Inter-service Communication | OpenFeign |
| Persistence | Spring Data JPA, Hibernate |
| Database | MySQL |
| Authentication | Spring Security, JWT |
| Resilience | Resilience4j |
| Monitoring | Spring Boot Actuator, Micrometer |
| Distributed Tracing | Micrometer Tracing, Brave, Zipkin |
| API Documentation | Springdoc OpenAPI |
| Testing | JUnit, Mockito, H2, JaCoCo |

## 3. High-Level Architecture

```mermaid
flowchart TB
    Client[Client / API Consumer]
    Gateway[API Gateway :8080]

    Eureka[Eureka Server :8761]
    Config[Config Server :8888]
    Zipkin[Zipkin :9411]

    Product[Product Service :8081]
    Order[Order Service :8082]
    User[User Service :8083]

    ProductDB[(product_db)]
    OrderDB[(order_db)]
    UserDB[(user_db)]

    Client --> Gateway

    Gateway --> Product
    Gateway --> Order
    Gateway --> User

    Order -->|OpenFeign| Product

    Product --> ProductDB
    Order --> OrderDB
    User --> UserDB

    Product -. Registration / Discovery .-> Eureka
    Order -. Registration / Discovery .-> Eureka
    User -. Registration / Discovery .-> Eureka
    Gateway -. Registration / Discovery .-> Eureka
    Config -. Registration .-> Eureka

    Gateway -. Configuration .-> Config
    Product -. Configuration .-> Config
    Order -. Configuration .-> Config
    User -. Configuration .-> Config

    Gateway -. Traces .-> Zipkin
    Product -. Traces .-> Zipkin
    Order -. Traces .-> Zipkin
    User -. Traces .-> Zipkin
```

## 4. Infrastructure Components

### 4.1 API Gateway

- Runs on port `8080`.
- Acts as the central entry point for client requests.
- Routes requests to business services using Eureka-based load balancing.
- Validates JWT tokens using Spring Security's reactive OAuth2 resource server support.
- Applies role-based authorization rules.

Configured routes:

| Route | Destination |
|---|---|
| `/api/products/**` | `PRODUCT-SERVICE` |
| `/api/orders/**` | `ORDER-SERVICE` |
| `/api/users/**` | `USER-SERVICE` |

The Gateway uses the JWT `roles` claim to determine user authorities.

### 4.2 Eureka Server

- Runs on port `8761`.
- Maintains the service registry.
- Allows registered services to discover one another by application name.
- Supports load-balanced service communication.

The business services, API Gateway, and Config Server register with Eureka. The Eureka Server itself does not register with or fetch its own registry.

### 4.3 Config Server

- Runs on port `8888`.
- Provides centralized configuration to the application services.
- Uses a local Git repository as its configuration source.
- Uses the `main` branch as its default configuration label.

The configuration repository contains:

- `application.yml` – shared configuration.
- `product-service.yml` – Product Service configuration.
- `order-service.yml` – Order Service configuration.
- `user-service.yml` – User Service configuration.
- `api-gateway.yml` – API Gateway configuration.

The API Gateway imports configuration from the Config Server and uses fail-fast configuration loading.

## 5. Business Services

### 5.1 Product Service

**Port:** `8081`

Responsibilities:

- Create, retrieve, update, and soft-delete products.
- Retrieve active products by category.
- Support pagination, sorting, and product-name search.
- Maintain product stock quantities.
- Provide internal endpoints for Order Service product lookup and stock operations.

The service uses Spring Data JPA and stores its data in `product_db`.

Product deletion is implemented as a soft delete by setting the product's `active` field to `false`.

Stock reservation and release are performed through repository-level update operations. Reservation checks that sufficient stock is available before reducing the quantity.

### 5.2 Order Service

**Port:** `8082`

Responsibilities:

- Create customer orders.
- Retrieve the authenticated customer's orders.
- Retrieve an order by ID or order number.
- Update order status with role-based authorization.
- Communicate with Product Service to validate products and manage stock.

The service uses OpenFeign to communicate with Product Service through service discovery.

It stores order information in `order_db`, including product details captured at the time of order creation.

Order items retain product ID, product name, unit price, quantity, and subtotal. This preserves the order's original product details even if the product catalog changes later.

### 5.3 User Service

**Port:** `8083`

Responsibilities:

- Register new users.
- Authenticate users.
- Generate JWT access tokens.
- Retrieve the authenticated user's profile.
- Allow administrators to retrieve registered users.

The service stores user information and roles in `user_db`.

Supported roles:

- `ROLE_USER`
- `ROLE_ADMIN`

Passwords are handled through Spring Security's password-encoding mechanism.

## 6. Service Communication

### 6.1 Client-to-Service Communication

External clients communicate through the API Gateway rather than directly accessing business service endpoints.

The Gateway routes requests to the appropriate service using the configured route predicates and Eureka service names.

### 6.2 Order Service to Product Service

Order Service uses Spring Cloud OpenFeign to communicate with Product Service.

The internal API operations are:

| Method | Internal endpoint | Purpose |
|---|---|---|
| GET | `/internal/products/{id}` | Retrieve product details |
| POST | `/internal/products/{id}/reserve` | Reserve product stock |
| POST | `/internal/products/{id}/release` | Release previously reserved stock |

The Feign configuration adds the `X-Internal-API-Key` header to internal requests.

Product Service validates this key through its `InternalApiKeyFilter`. Requests with a missing or invalid key are rejected.

The internal endpoints are separate from the public product API.

### 6.3 Order Creation Flow

1. The customer submits an order request through the API Gateway.
2. The Gateway validates the JWT and forwards the request to Order Service.
3. Order Service obtains the authenticated customer's email from the security context.
4. It validates the order items and checks for duplicate product IDs.
5. It retrieves product information from Product Service using OpenFeign.
6. It verifies product availability and stock requirements.
7. It calculates order item subtotals and the total order amount using the retrieved product prices.
8. It reserves the required stock through Product Service.
9. It saves the order and its item details in `order_db`.
10. The created order response is returned to the client.

If a later stock reservation or order persistence operation fails, Order Service attempts to release stock that was already reserved.

This is a compensating-operation approach. The services use separate databases, so the workflow does not rely on a single distributed database transaction.

## 7. Database Architecture

Each business service owns and manages its own database.

| Service | Database |
|---|---|
| Product Service | `product_db` |
| Order Service | `order_db` |
| User Service | `user_db` |

Database ownership keeps service data independent.

- Product Service manages product and inventory data.
- Order Service manages orders and order items.
- User Service manages user accounts and roles.
- Services access another service's data through its API rather than directly querying its database.

## 8. Security Architecture

### 8.1 JWT Authentication

User Service authenticates users and generates JWT access tokens.

The API Gateway validates incoming JWT tokens and extracts user authorities from the `roles` claim.

Business services also apply Spring Security JWT authentication to their protected endpoints.

### 8.2 Authorization

| Operation | Access |
|---|---|
| User registration | Public |
| User login | Public |
| View own profile | Authenticated |
| Retrieve all users | ADMIN |
| View products | Public GET |
| Create, update, or delete products | ADMIN |
| Create and retrieve own orders | Authenticated |
| Update order status | ADMIN |

Order retrieval is scoped to the authenticated customer. The service uses the authenticated email to prevent customers from retrieving another customer's orders.

### 8.3 Internal Service Authentication

Order Service authenticates its internal requests to Product Service using an API key.

- Header: `X-Internal-API-Key`
- Client-side configuration: Feign `RequestInterceptor`
- Server-side validation: Product Service `InternalApiKeyFilter`

The filter uses a constant-time comparison for API-key validation and establishes a `ROLE_SERVICE` authentication for valid internal requests.

## 9. Resilience and Fault Handling

Order Service uses Resilience4j to improve the reliability of Product Service read operations.

### 9.1 Retry

The `productServiceRead` retry configuration:

- Maximum attempts: `3`
- Wait duration: `500ms`
- Retries configured for selected server and connection failures.
- Does not retry product-not-found or bad-request responses.

### 9.2 Circuit Breaker

The `productService` circuit breaker uses:

- Sliding window size: `10` calls.
- Minimum calls: `5`.
- Failure rate threshold: `50%`.
- Open-state wait duration: `10 seconds`.
- Half-open permitted calls: `3`.
- Product-not-found responses are excluded from failure counting.

The circuit breaker provides a fallback response when Product Service is unavailable or a product cannot be retrieved.

### 9.3 Feign Timeouts

| Timeout | Value |
|---|---:|
| Connection timeout | 3 seconds |
| Read timeout | 5 seconds |

The retry and circuit-breaker wrappers are applied to product reads. Stock reservation and release calls are not wrapped in the read retry operation.

## 10. Monitoring and Distributed Tracing

The application uses Spring Boot Actuator and Micrometer for operational monitoring.

Exposed management endpoints include:

- `/actuator/health`
- `/actuator/info`
- `/actuator/metrics`
- `/actuator/prometheus`

Micrometer Tracing with Brave is used to collect distributed traces.

Zipkin receives trace data at:

`http://localhost:9411/api/v2/spans`

The configured sampling probability is `1.0`, meaning all traces are sampled in the current configuration.

OpenFeign Micrometer integration is enabled for tracing service-to-service calls.

This makes it possible to follow a request across the Gateway, Order Service, and Product Service.

## 11. API Documentation

Springdoc OpenAPI is used to document REST APIs.

The services expose Swagger UI and OpenAPI endpoints through their respective application ports, subject to the configured security rules.

## 12. Service Ports Summary

| Component | Port |
|---|---:|
| API Gateway | 8080 |
| Product Service | 8081 |
| Order Service | 8082 |
| User Service | 8083 |
| Eureka Server | 8761 |
| Config Server | 8888 |
| Zipkin | 9411 |
| MySQL | 3306 |

## 13. Design Benefits

- **Independent services:** Business capabilities are separated into independently deployable services.
- **Database ownership:** Each business service manages its own data.
- **Centralized configuration:** Configuration is maintained in a Git-backed Config Server.
- **Service discovery:** Eureka removes the need to hardcode service instance locations.
- **Centralized entry point:** API Gateway handles external routing and JWT authorization.
- **Secure internal communication:** API-key validation protects Product Service internal endpoints.
- **Fault tolerance:** Retry and circuit-breaker mechanisms improve resilience for product reads.
- **Data consistency handling:** Compensating stock-release operations help handle failures during order creation.
- **Observability:** Actuator, Prometheus metrics, and distributed tracing support monitoring and troubleshooting.

