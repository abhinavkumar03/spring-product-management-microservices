# AI Agent Handoff --- Spring Product Management Microservices POC

> **Purpose:** This file is the single handoff document for any AI
> coding agent continuing this POC. Read this file first. It records the
> agreed architecture, technology choices, development sequence, current
> progress, decisions, and next actions so the agent does not need to
> rediscover the plan by exploring the entire repository.

## 1. Project identity

-   **Project:** Spring Product Management Microservices POC
-   **Organization/context:** Tenarai internal POC
-   **Employee ID:** `124513`
-   **Required submission folder:** `124513_Abhinav_POC`
-   **Suggested local path:** `~/Projects/124513_Abhinav_POC`
-   **Primary language:** Java
-   **Build tool:** Maven
-   **IDE:** IntelliJ IDEA
-   **Development machine:** macOS
-   **User-reported environment:** Java 21, IntelliJ IDEA, MySQL
    installed, Maven installed
-   **Progress status:** Initial environment reported ready; root
    project setup has been instructed but not yet confirmed as
    completed.

## 2. Instructions for the next AI agent

1.  Read this document before making changes.
2.  Treat the **Current progress and next action** section as the source
    of truth for where work stopped.
3.  Do not assume a task is complete merely because instructions or code
    were previously provided. Ask for terminal output or inspect the
    relevant file before marking it complete.
4.  Do not recreate or replace existing work without first checking
    whether it exists.
5.  Keep the implementation aligned with the POC requirements and this
    plan. If a technical incompatibility requires a change, explain the
    reason and update this document.
6.  Work incrementally. Implement one milestone, compile/run it, test
    it, and only then proceed.
7.  Explain important design decisions and assumptions in code comments
    where useful. Avoid comments that merely restate obvious code.
8.  Prefer simple, maintainable, evaluation-friendly code over
    unnecessary complexity.
9.  Never commit real credentials, database passwords, JWT secrets,
    tokens, or private keys. Use environment variables and provide safe
    example configuration.
10. Keep the submission deliverables, including JSON request data and
    URI/API documentation, up to date.
11. The user is learning Spring and microservices. Explain the purpose
    of each component and how requests flow through the system; do not
    merely paste code.
12. Before changing versions or dependencies, verify compatibility with
    the selected Spring Boot and Spring Cloud release trains.

## 3. POC objective and required capabilities

Build an e-commerce Product Management System using Spring Boot, Spring
REST, Spring Data JPA, and Spring Cloud.

### Required services

-   **Product Service:** Product creation/management as appropriate,
    product listing, product retrieval/details, persistence.
-   **Order Service:** Order placement, retrieval, status
    updates/tracking; fetch product details from Product Service during
    order placement.
-   **User Service:** User registration, login, profile retrieval,
    authentication, and authorization.

### Cross-cutting requirements

-   Netflix Eureka service discovery; all application services register
    with Eureka.
-   OpenFeign for Order Service → Product Service communication.
-   Independent database/schema ownership for each business
    microservice.
-   Spring Cloud Gateway as the client-facing API gateway.
-   Spring Cloud Config Server backed by a local Git repository.
-   Spring Security and access-token authentication (JWT is the planned
    implementation).
-   Secure service-to-service communication.
-   Distributed tracing and monitoring.
-   Resilience4j fault tolerance and a demonstrable unavailable-service
    scenario.
-   Unit and integration tests.
-   JaCoCo coverage reports for every microservice.
-   Swagger/OpenAPI documentation for each service.
-   Setup/run documentation and presentation material.
-   Docker and Docker Compose are optional in the brief but are included
    in this plan because they make the complete system easier to
    demonstrate.
-   Submission must include JSON data and a URI file/document.

## 4. Agreed technology baseline

Use this baseline unless a verified compatibility issue or explicit
project requirement forces a change.

  Area               Planned technology
  ------------------ ----------------------------------------------
  Java               21
  Spring Boot        3.5.x; root POM was drafted with 3.5.7
  Spring Cloud       2025.0.x; root POM was drafted with 2025.0.0
  Build              Maven 3.9.x
  Database           MySQL 8.x
  Persistence        Spring Data JPA / Hibernate
  Discovery          Spring Cloud Netflix Eureka
  Gateway            Spring Cloud Gateway
  Service calls      Spring Cloud OpenFeign
  Central config     Spring Cloud Config Server
  Security           Spring Security + JWT
  Resilience         Resilience4j
  Health/metrics     Spring Boot Actuator
  Tracing            Micrometer Tracing + Zipkin
  API docs           Springdoc OpenAPI
  Tests              JUnit 5, Mockito, Spring Boot Test
  Coverage           JaCoCo
  Containerization   Docker, Docker Compose
  Source control     Git; GitHub remote may be configured later

### Compatibility notes

-   Spring Cloud Sleuth is not the right choice for Spring Boot 3.x. Use
    Micrometer Tracing with Zipkin for distributed tracing instead.
    Document this substitution in the final presentation as the
    supported successor approach.
-   Keep Spring Boot and Spring Cloud versions on a compatible
    release-train combination. Do not mix arbitrary versions.
-   The initial root POM draft uses `spring-boot.version=3.5.7` and
    `spring-cloud.version=2025.0.0`. Verify that these versions resolve
    and are compatible before building services.
-   Springdoc OpenAPI versions must be selected to support Spring Boot
    3.5.
-   Spring Cloud Gateway should use the compatible reactive gateway
    starter. Avoid adding MVC-only dependencies to the Gateway
    application unless deliberately required.
-   Do not add Spring Cloud Sleuth dependencies.

## 5. Planned architecture and request flow

### Applications

1.  `eureka-server`
2.  `config-server`
3.  `api-gateway`
4.  `product-service`
5.  `order-service`
6.  `user-service`

### Logical architecture

``` text
                    Client / Postman
                           |
                           v
                     API Gateway
                           |
             +-------------+-------------+
             |             |             |
             v             v             v
       Product Service  Order Service  User Service
             ^             |
             |             |
             +-- OpenFeign-+
             |
       Product DB       Order DB       User DB

       All application services register with Eureka.
       Config Server reads externalized configuration
       from the local Git-backed config-repo.
       Micrometer Tracing exports traces to Zipkin.
```

### Order placement flow

1.  Client sends an authenticated order request to API Gateway.
2.  Gateway routes the request to Order Service.
3.  Order Service validates the authenticated user identity and request
    payload.
4.  Order Service calls Product Service through an OpenFeign client,
    resolving the service through Eureka.
5.  Product Service returns the current product details and price.
6.  Order Service validates product availability/quantity and calculates
    the order total using a server-side price, never a client-supplied
    price.
7.  Order Service stores an order snapshot (product name, unit price,
    quantity, and total) in its own database.
8.  Client retrieves order details/status through the gateway.

### Data ownership and consistency decisions

-   Each business service owns its own database/schema. No service
    directly reads or writes another service's tables.
-   Do not create cross-database JPA relationships.
-   Store a product snapshot in an order so historical order details do
    not change when a product is later edited.
-   Product validation and order persistence cannot be one ACID
    transaction across independent services. Explain the boundary and
    handle downstream failures cleanly.
-   Use explicit DTOs between services and at API boundaries; do not
    expose JPA entities directly.
-   Use consistent error responses and appropriate HTTP status codes.
-   Avoid distributed transactions for this POC unless a concrete
    requirement makes them necessary.

## 6. Planned repository structure

The intended root layout is:

``` text
124513_Abhinav_POC/
├── pom.xml
├── README.md
├── .gitignore
│
├── infrastructure/
│   ├── eureka-server/
│   ├── config-server/
│   └── api-gateway/
│
├── services/
│   ├── product-service/
│   ├── order-service/
│   └── user-service/
│
├── config-repo/
│   ├── application.yml
│   ├── product-service.yml
│   ├── order-service.yml
│   ├── user-service.yml
│   └── api-gateway.yml
│
├── database/
│   ├── product-db.sql
│   ├── order-db.sql
│   └── user-db.sql
│
├── postman/
│   ├── Product-Management-API.json
│   └── Product-Management-Environment.json
│
├── documentation/
│   ├── architecture.md
│   ├── API-DOCUMENTATION.md
│   └── presentation.md
│
├── docker/
│   └── docker-compose.yml
│
└── reports/
    └── jacoco/
```

Notes:

-   This is a planned layout, not proof that these folders or files
    already exist.
-   Root Maven project is intended to be a parent/aggregator
    (`packaging=pom`). Add Maven `<modules>` entries only as the child
    application POMs are created.
-   Each runnable application should have its own child `pom.xml` and
    Spring Boot main class.
-   The `config-repo/` directory must be initialized as a separate local
    Git repository because Spring Cloud Config's native Git backend
    expects a Git repository. Do not accidentally make it part of the
    root Git repository only; it can be a nested repository. Document
    how to initialize and commit its configuration.
-   Keep secrets out of committed config. Use environment-variable
    placeholders and a safe `.env.example`.

## 7. Development roadmap and acceptance criteria

### Phase 1 --- Environment and root repository setup

Tasks: - Verify `java -version`, `javac -version`, `mvn -version`,
`mysql --version`, and `git --version`. - Confirm Maven is using Java
21. - Create `~/Projects/124513_Abhinav_POC`. - Create the planned
directory structure. - Initialize the root Git repository. - Add
`.gitignore`. - Add root parent/aggregator `pom.xml`. - Open the root
project in IntelliJ IDEA and set Project SDK/Maven JDK to Java 21. - Run
`mvn validate`.

Acceptance: - Environment versions are verified from actual command
output. - IntelliJ imports the root Maven project without errors. -
`mvn validate` ends with `BUILD SUCCESS`. - Git status is clean or only
contains intended initial project files.

### Phase 1 Progress: Project Setup & Root Maven POM

- [x] Verified `java -version` (Java 21 active)
- [x] Verified `mvn -version` (Maven using Java 21)
- [x] Verified `mysql --version` and `git --version`
- [x] Created project root `~/Projects/124513_Abhinav_POC` and directory structure (`infrastructure`, `services`, `config-repo`, `database`, `postman`, `documentation`, `docker`, `reports`)
- [x] Initialized Git repository (`git init`) and created `.gitignore`
- [x] Created root `pom.xml` with centralized Spring Boot and Spring Cloud dependency management
- [x] Opened project in IntelliJ IDEA and configured Project SDK and Maven JDK to Java 21
- [x] Ran `mvn validate` and confirmed `BUILD SUCCESS`

### Phase 2 --- Infrastructure services

Build in this order: 1. Eureka Server. 2. Config Server using the local
Git-backed `config-repo`. 3. API Gateway with routes to the three
business services.

Acceptance: - Eureka dashboard is reachable at
`http://localhost:8761`. - Config Server successfully serves each
service's configuration. - Gateway starts and routes requests to
registered services. - Startup order and ports are documented.

### Eureka Server Progress

- [x] Created Eureka Server module
- [x] Registered module in root Maven POM
- [x] Added Eureka Server dependency
- [x] Implemented `EurekaServerApplication`
- [x] Configured `application.yml`
- [x] Maven build successful
- [x] Eureka application starts successfully
- [x] Dashboard accessible at `localhost:8761`
- [x] Actuator health returns `UP`
- [x] Git commit created

### Config Server Progress

- [x] Config Server module added to root `pom.xml`
- [x] Config Server POM created
- [x] `ConfigServerApplication` starts successfully
- [x] Local `config-repo` initialized with branch `main`
- [x] Configuration files committed successfully
- [x] Maven build reports `BUILD SUCCESS`
- [x] Config Server health endpoint returns `UP`
- [x] Product Service configuration endpoint returns JSON
- [x] `CONFIG-SERVER` appears in Eureka dashboard

### API Gateway Implementation Progress 

- [x] Gateway module added to root `pom.xml`
- [x] Gateway POM created with WebFlux starter
- [x] Main application class created
- [x] Gateway `application.yml` configured
- [x] `api-gateway.yml` added to `config-repo`
- [x] Configuration changes committed to Git
- [x] Maven build successful
- [x] Gateway health returns `UP`
- [x] Three routes visible in Gateway actuator
- [x] `API-GATEWAY` registered in Eureka

### Phase 3 --- Product Service

Implement: - Product entity and database mapping. - Repository, service
layer, controller, request/response DTOs. -
Create/list/get/update/delete operations as appropriate to the POC. -
Validation, not-found handling, and consistent error responses. - MySQL
integration and seed/sample data. - OpenAPI documentation. - Unit and
integration tests.

Acceptance: - Product APIs work through the service and gateway. - Data
persists in `product_db`. - Invalid input and unknown product IDs return
appropriate errors. - Tests pass.

### Product Service Foundation

- [x] Product Service module added to root POM
- [x] Directory structure created
- [x] Product Service POM created
- [x] Main application class created
- [x] Local `application.yml` created
- [x] Config repository updated and committed
- [x] MySQL `product_db` created
- [x] Maven build successful

### Entity and Repository Progress

- [x] `Product.java` created
- [x] `ProductRepository.java` created
- [x] Maven build successful
- [x] Product Service starts successfully
- [x] `products` table created in MySQL
- [x] Table columns match the entity

**Gateway Base URL:** `http://localhost:8080/api/products`  
**Service Base URL (Direct):** `http://localhost:8081/api/products`  
**Service Discovery & Config:** Eureka (`http://localhost:8761`), Config Server (`http://localhost:8888`)  
**Database:** MySQL (`product_db` -> `products`)

### Verification Checklist

- [x] `ProductController.java` created
- [x] Maven build successful
- [x] Product Service starts successfully
- [x] `POST` creates product through Gateway
- [x] `GET` all products works
- [x] `GET` product by ID works
- [x] Category filtering works
- [x] `PUT` updates product
- [x] `DELETE` performs soft delete
- [x] Invalid product request returns `400`

### Sample Verification Commands

#### 1. Create Product (`POST /api/products`)

```bash
curl -i -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "iPhone 17",
    "description": "Apple smartphone with advanced camera",
    "price": 79999.00,
    "stockQuantity": 25,
    "category": "Electronics"
  }'
```

#### 2. Get All Active Products (`GET /api/products`)
```bash
curl -i -s http://localhost:8080/api/products
```

#### 3. Get Product by ID (`GET /api/products/{id}`)
```bash
curl -i -s http://localhost:8080/api/products/1
```

#### 4. Filter by Category (`GET /api/products/category/{category}`)
```bash
curl -i -s "http://localhost:8080/api/products/category/Electronics"
```

#### 5. Update Product (`PUT /api/products/{id})
```bash
curl -i -s -X PUT http://localhost:8080/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "iPhone 17 Pro",
    "description": "Updated smartphone details",
    "price": 119999.00,
    "stockQuantity": 15,
    "category": "Electronics"
  }'
```

### Target Status Mapping
| Scenario | Expected HTTP Status |
| :--- | :--- |
| Product created successfully | `201 Created` |
| Product not found / inactive (`active == false`) | `404 Not Found` |
| Invalid request or validation failure | `400 Bad Request` |
| Database constraint conflict | `409 Conflict` |
| Unexpected server error | `500 Internal Server Error` |

#### 6. Soft Delete Product (`DELETE /api/products/{id})
```bash
curl -i -s -X DELETE http://localhost:8080/api/products/1
```


### Phase 4 --- User Service

Implement: - User registration. - Password hashing with a secure
password encoder. - Login and JWT access-token issuance. - Profile
retrieval. - Role/authority model and authorization rules. - Validation
and safe error handling. - MySQL integration in `user_db`. - OpenAPI
documentation and tests.

Acceptance: - Registration and login work. - Passwords are never stored
in plaintext or returned by APIs. - A valid token can access protected
endpoints. - Invalid/expired tokens and unauthorized roles are
rejected. - Tests pass.

### Phase 5 --- Order Service and Feign communication

Implement: - Order and order-item models. - Create order, retrieve
order, list current user's orders, and update order status according to
defined authorization rules. - OpenFeign Product Service client. -
Product existence/availability and price validation. - Server-side total
calculation. - Persist order snapshots in `order_db`. - Handle Product
Service timeout/unavailability. - OpenAPI documentation and tests.

Acceptance: - Order placement fetches product information through Feign,
not by querying Product DB. - Correct order totals are persisted. -
Unknown/unavailable products are handled safely. - Users cannot retrieve
another user's orders. - Tests prove both successful and failed
downstream calls.

### Phase 6 --- Security integration

Implement: - JWT validation at the appropriate boundary. - Gateway route
security and service-level authorization as appropriate. - A clear trust
model for identity propagation between gateway and services. -
Service-to-service protection; do not assume Eureka or an internal
network provides authentication. - Keep signing secrets outside source
control.

Acceptance: - Public and protected routes behave as documented. - User
identity/roles are validated, not blindly trusted from arbitrary
headers. - Internal calls cannot impersonate a user by supplying an
untrusted identity header.

### Phase 7 --- Resilience, health, logging, and tracing

Implement: - Resilience4j timeout, retry only where safe, and circuit
breaker for Product Service calls. - Fallback/error behavior that does
not create an invalid order. - Actuator health endpoints. -
Structured/log-correlated request logging. - Micrometer Tracing and
Zipkin exporter. - Demonstration of a downstream service outage.

Acceptance: - Health endpoints report service status. - Trace IDs
correlate requests across Gateway, Order, and Product. - When Product
Service is unavailable, order placement fails gracefully and does not
persist a misleading successful order. - Circuit-breaker behavior is
demonstrable and documented.

### Phase 8 --- Testing and JaCoCo

Implement: - Unit tests for service/business logic. - Controller/API
tests. - Repository/database integration tests. - Feign client and
downstream failure tests. - Security tests. - JaCoCo reports for each
microservice.

Acceptance: - All tests pass. - Coverage reports are generated for each
service. - Do not claim a coverage percentage unless confirmed by the
generated report. - Record the command used to generate reports.

### Phase 9 --- Docker and orchestration

Implement: - Dockerfile for each application. - Docker Compose for
infrastructure, databases, Zipkin, and applications. - Health checks and
dependency readiness where appropriate. - Environment-based
configuration.

Acceptance: - The full system can be started from documented commands. -
No secrets are hard-coded in images or committed files. - Containers can
reach each other using Compose service names.

### Phase 10 --- Submission and presentation

Deliver: - Source code. - SQL/schema and sample JSON data. - Postman
collection and environment JSON. - URI/API endpoint reference document
(the brief says "URI file"; provide a clear URI list, preferably
`documentation/URI-DOCUMENTATION.md`). - README with prerequisites,
configuration, startup order, ports, test commands, and
troubleshooting. - Architecture diagram and service communication
flow. - JaCoCo reports. - Swagger/OpenAPI access details. - Presentation
covering use case, architecture, features, challenges, trade-offs,
testing, resilience demo, and lessons learned.

Acceptance: - A clean checkout can be configured and started using only
the documentation. - All required JSON and URI deliverables are
present. - Demo flow works end to end.

## 8. Coding conventions and design rules

-   Use layered organization: controller → service → repository.
-   Keep controllers thin; business logic belongs in services.
-   Use constructor injection; avoid field injection.
-   Use DTOs for request/response contracts.
-   Validate incoming data with Jakarta Bean Validation.
-   Use `@ControllerAdvice` / centralized exception handling.
-   Use meaningful names and consistent package structure,
    e.g. `com.tenarai.poc.product`.
-   Use `BigDecimal` for money; do not use `double` or `float` for
    currency.
-   Use `LocalDateTime` or `Instant` consistently for timestamps;
    document timezone behavior.
-   Use enums for order status and roles where appropriate.
-   Hash passwords with BCrypt or an appropriate secure password
    encoder.
-   Never log passwords, access tokens, secrets, or sensitive personal
    information.
-   Do not return stack traces or internal exception details to API
    clients.
-   Use database migrations (Flyway is a reasonable choice) or clearly
    documented schema management; avoid relying on accidental Hibernate
    schema state in production-like setup.
-   Add comments to explain non-obvious assumptions, trade-offs, and
    design decisions.
-   Keep each service independently buildable and runnable.

## 9. Planned local ports

These are proposed port assignments; confirm and record them when
creating configuration.

  Application         Port
  ----------------- ------
  API Gateway         8080
  Product Service     8081
  Order Service       8082
  User Service        8083
  Eureka Server       8761
  Config Server       8888
  Zipkin              9411
  MySQL               3306

Each business service should use its own database/schema and dedicated
credentials where practical.

## 10. Current progress and next action

### User-provided environment information

-   [x] User reports Java 21 installed.
-   [x] User reports IntelliJ IDEA available.
-   [x] User reports MySQL installed.
-   [x] User reports Maven installed.
-   [ ] Actual version outputs have not yet been shared.
-   [ ] Git installation/version has not yet been confirmed.

### Setup work already instructed, but not yet confirmed completed

-   [ ] Create `~/Projects/124513_Abhinav_POC`.
-   [ ] Create planned directories.
-   [ ] Run `git init` in project root.
-   [ ] Create `.gitignore`.
-   [ ] Create root `pom.xml` with Java 21, Spring Boot 3.5.7, Spring
    Cloud 2025.0.0, dependency management, and plugin management.
-   [ ] Open/import project in IntelliJ IDEA.
-   [ ] Set Project SDK and Maven JDK to Java 21.
-   [ ] Run `mvn validate` and confirm `BUILD SUCCESS`.

### Exact next action for the next agent

**Continue Phase 1 verification. Do not start Eureka Server yet.**

Ask the user to run the following commands from the project root (or
first create the root folder if it does not exist) and share the output:

``` bash
java -version
javac -version
mvn -version
mysql --version
git --version
pwd
find . -maxdepth 3 -type f -print | sort
mvn validate
```

Use the output to determine which setup items are complete. If files are
missing, guide the user through creating only those files. If
`mvn validate` fails, diagnose and fix that before proceeding.

**Move to Phase 2 only after the root POM validates successfully and the
project structure is confirmed.** The first Phase 2 implementation is
Eureka Server.

## 11. Completion tracking format

At the end of each work session, update this document's "Current
progress and next action" section. Use these states:

-   `NOT STARTED`
-   `IN PROGRESS`
-   `BLOCKED`
-   `DONE` (only after command/test/runtime evidence)

For each completed milestone, record: - What changed (files/modules). -
Commands executed. - Test/build result. - Any known limitation or
follow-up. - The exact next action.

Do not mark a feature complete based only on code generation. It must
compile and, where applicable, run and pass its relevant test.

------------------------------------------------------------------------

**Handoff rule:** An AI agent should be able to resume by reading this
file and checking only the specific files/command outputs needed for the
current milestone---not by exploring the entire repository from scratch.
