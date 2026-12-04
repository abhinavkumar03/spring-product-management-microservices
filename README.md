# Product Management Microservices POC

A Spring Boot-based e-commerce backend demonstrating microservices architecture through product management, order processing, and user authentication.

## 1. Technologies

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.7 |
| Microservices | Spring Cloud 2025.0.0 |
| Build Tool | Maven |
| Database | MySQL |
| ORM | Spring Data JPA / Hibernate |
| API Gateway | Spring Cloud Gateway |
| Service Discovery | Netflix Eureka |
| Inter-service Communication | OpenFeign |
| Configuration Management | Spring Cloud Config |
| Security | Spring Security, JWT, BCrypt |
| Fault Tolerance | Resilience4j |
| Monitoring | Spring Boot Actuator, Micrometer, Prometheus |
| Distributed Tracing | Zipkin |
| API Documentation | Springdoc OpenAPI / Swagger |
| Testing | JUnit 5, Mockito, H2 |
| Code Coverage | JaCoCo |

## 2. Architecture Overview

The application consists of three business microservices and three infrastructure services.

**Business Services**

- **Product Service:** Product catalog and inventory management.
- **Order Service:** Order creation, retrieval, status management, and stock reservation.
- **User Service:** User registration, authentication, authorization, and profile management.

**Infrastructure Services**

- **API Gateway:** Central entry point for client requests and request routing.
- **Eureka Server:** Service registration and discovery.
- **Config Server:** Centralized configuration management using a local Git repository.

Order Service communicates with Product Service using OpenFeign and Eureka service discovery. Each business service maintains its own database.

## 3. Service Ports

| Application | Port |
|---|---:|
| API Gateway | 8080 |
| Product Service | 8081 |
| Order Service | 8082 |
| User Service | 8083 |
| Eureka Discovery Server | 8761 |
| Config Server | 8888 |
| Zipkin | 9411 |
| MySQL | 3306 |

## 4. Prerequisites

Install the following:

- JDK 21
- Apache Maven
- MySQL 8.x
- Git
- Postman (optional, for API testing)

Verify Java and Maven:

```bash
java -version
mvn -version
```

## 5. Database Configuration

The application uses three separate MySQL databases:

| Service | Database |
|---|---|
| Product Service | `product_db` |
| Order Service | `order_db` |
| User Service | `user_db` |

The database connection settings are maintained in the Config Server repository.

Default connection URLs use `localhost:3306`. The configured JDBC URLs support database creation if the MySQL user has the required privileges. Hibernate is configured with `ddl-auto: update` to manage table schemas.

Configure the database username and password through environment variables before starting the services.

## 6. Environment Variables

Configure the following environment variables:

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | JWT signing and validation secret |
| `INTERNAL_SERVICE_KEY` | Authentication key for internal service communication |
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `DB_URL` | Optional Product Service database URL |
| `ORDER_DB_URL` | Optional Order Service database URL |
| `USER_DB_URL` | Optional User Service database URL |
| `CONFIG_REPO_URI` | Optional Config Server Git repository location |

Use strong secret values and keep credentials outside source control.

## 7. Configuration Repository

The project uses a separate Git repository located in:

```text
config-repo/
├── application.yml
├── product-service.yml
├── order-service.yml
├── user-service.yml
└── api-gateway.yml
```

The Config Server uses:

- Default repository location: `file:./config-repo`
- Default Git branch: `main`
- Clone on startup: enabled

Ensure the repository is initialized and the `main` branch exists before starting Config Server.

## 8. Build the Project

From the project root directory, execute:

```bash
mvn clean verify
```

This command cleans, compiles, tests, packages, and verifies all Maven modules.

## 9. Application Startup Sequence

Start the applications in the following order:

1. MySQL Server
2. Eureka Discovery Server
3. Config Server
4. API Gateway
5. Product Service
6. User Service
7. Order Service
8. Zipkin (for distributed tracing)

Run each Spring Boot application from the project root in a separate terminal.

**Eureka Discovery Server**

```bash
mvn spring-boot:run -pl infrastructure/eureka-server
```

**Config Server**

```bash
mvn spring-boot:run -pl infrastructure/config-server
```

**API Gateway**

```bash
mvn spring-boot:run -pl infrastructure/api-gateway
```

**Product Service**

```bash
mvn spring-boot:run -pl services/product-service
```

**User Service**

```bash
mvn spring-boot:run -pl services/user-service
```

**Order Service**

```bash
mvn spring-boot:run -pl services/order-service
```

Zipkin runs separately and is available at:

http://localhost:9411

## 10. Useful URLs

| Component | URL |
|---|---|
| API Gateway | http://localhost:8080 |
| Eureka Dashboard | http://localhost:8761 |
| Config Server | http://localhost:8888 |
| Zipkin Dashboard | http://localhost:9411 |

---

**Project:** Product Management Microservices POC  
**Version:** 1.0.0