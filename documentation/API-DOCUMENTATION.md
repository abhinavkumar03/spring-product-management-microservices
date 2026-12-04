# API Documentation

## 1. Overview

This document describes the REST APIs exposed by the Product Management Microservices POC.

The system provides three business services:

- **Product Service** – Product catalog and inventory management.
- **Order Service** – Order creation, retrieval, and status management.
- **User Service** – User registration, authentication, and profile management.

All external API requests should be sent through the API Gateway.

## 2. Base URL and Service Ports

### API Gateway

```text
http://localhost:8080
```

### Internal Service URLs

| Service | Base URL |
|---|---|
| Product Service | `http://localhost:8081` |
| Order Service | `http://localhost:8082` |
| User Service | `http://localhost:8083` |

Use the API Gateway URL for normal client requests. Direct service URLs are intended for internal communication and local development/testing.

## 3. Authentication and Authorization

The application uses Spring Security and JWT-based authentication.

### Authentication Flow

1. Register a user using the registration endpoint.
2. Log in using the registered email and password.
3. The login endpoint returns a JWT access token.
4. Include the token in the `Authorization` header when accessing protected endpoints.

Example:

```http
Authorization: Bearer <access_token>
```

### User Roles

| Role | Permissions |
|---|---|
| USER | Access authenticated user functionality and their own orders |
| ADMIN | Manage products, view users, and update order statuses |

The application also uses an internal API key for communication between Order Service and Product Service. This is separate from user JWT authentication.

Internal requests use:

```http
X-Internal-API-Key: <internal_service_key>
```

## 4. Product Service APIs

**Base Path:** `/api/products`

Product Service manages product information, product availability, and inventory.

### 4.1 Create Product

Creates a new product.

- **Method:** `POST`
- **Endpoint:** `/api/products`
- **Authorization:** ADMIN
- **Success Status:** `201 Created`

Request Body:

```json
{
  "name": "Laptop",
  "description": "Business laptop",
  "price": 55000.00,
  "stockQuantity": 20,
  "category": "Electronics"
}
```

Field descriptions:

| Field | Type | Validation |
|---|---|---|
| name | String | Required, maximum 150 characters |
| description | String | Maximum 1000 characters |
| price | Decimal | Required, minimum 0.01 |
| stockQuantity | Integer | Required, minimum 0 |
| category | String | Maximum 100 characters |

Response:

```json
{
  "id": 1,
  "name": "Laptop",
  "description": "Business laptop",
  "price": 55000.00,
  "stockQuantity": 20,
  "category": "Electronics",
  "active": true,
  "createdAt": "2026-12-04T10:30:00",
  "updatedAt": "2026-12-04T10:30:00"
}
```

### 4.2 Get All Active Products

Retrieves all active products.

- **Method:** `GET`
- **Endpoint:** `/api/products`
- **Authorization:** Public
- **Success Status:** `200 OK`

### 4.3 Get Products with Pagination

Retrieves products using pagination, sorting, and optional search filters.

- **Method:** `GET`
- **Endpoint:** `/api/products/page`
- **Authorization:** Public
- **Success Status:** `200 OK`

Query Parameters:

| Parameter | Type | Default | Description |
|---|---|---|---|
| page | Integer | 0 | Page number |
| size | Integer | 10 | Number of records per page |
| sortBy | String | id | Field used for sorting |
| direction | String | ASC | Sorting direction |
| search | String | — | Optional search term |
| category | String | — | Optional category filter |

Example:

```http
GET /api/products/page?page=0&size=10&sortBy=price&direction=DESC
```

Response:

```json
{
  "products": [
    {
      "id": 1,
      "name": "Laptop",
      "description": "Business laptop",
      "price": 55000.00,
      "stockQuantity": 20,
      "category": "Electronics",
      "active": true,
      "createdAt": "2026-12-04T10:30:00",
      "updatedAt": "2026-12-04T10:30:00"
    }
  ],
  "currentPage": 0,
  "pageSize": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

### 4.4 Get Product by ID

Retrieves a product using its ID.

- **Method:** `GET`
- **Endpoint:** `/api/products/{id}`
- **Authorization:** Public
- **Success Status:** `200 OK`

Example:

```http
GET /api/products/1
```

### 4.5 Get Products by Category

Retrieves active products belonging to a specified category.

- **Method:** `GET`
- **Endpoint:** `/api/products/category/{category}`
- **Authorization:** Public
- **Success Status:** `200 OK`

Example:

```http
GET /api/products/category/Electronics
```

### 4.6 Update Product

Updates an existing product.

- **Method:** `PUT`
- **Endpoint:** `/api/products/{id}`
- **Authorization:** ADMIN
- **Success Status:** `200 OK`

Request Body:

```json
{
  "name": "Updated Laptop",
  "description": "Updated business laptop",
  "price": 60000.00,
  "stockQuantity": 25,
  "category": "Electronics"
}
```

### 4.7 Delete Product

Performs a soft delete by marking the product as inactive.

- **Method:** `DELETE`
- **Endpoint:** `/api/products/{id}`
- **Authorization:** ADMIN
- **Success Status:** `204 No Content`

Example:

```http
DELETE /api/products/1
```

## 5. Order Service APIs

**Base Path:** `/api/orders`

Order Service manages order creation, retrieval, and order status updates.

### 5.1 Create Order

Creates an order for the authenticated user.

During order creation, Order Service communicates with Product Service to retrieve product information and reserve inventory.

- **Method:** `POST`
- **Endpoint:** `/api/orders`
- **Authorization:** USER or ADMIN
- **Success Status:** `201 Created`

Request Body:

```json
{
  "items": [
    {
      "productId": 1,
      "quantity": 2
    },
    {
      "productId": 2,
      "quantity": 1
    }
  ]
}
```

Response:

```json
{
  "id": 1,
  "orderNumber": "ORD-EXAMPLE",
  "customerEmail": "user@example.com",
  "totalAmount": 65000.00,
  "status": "PENDING",
  "items": [
    {
      "productId": 1,
      "productName": "Laptop",
      "unitPrice": 30000.00,
      "quantity": 2,
      "subtotal": 60000.00
    },
    {
      "productId": 2,
      "productName": "Mouse",
      "unitPrice": 5000.00,
      "quantity": 1,
      "subtotal": 5000.00
    }
  ],
  "createdAt": "2026-12-04T10:30:00",
  "updatedAt": "2026-12-04T10:30:00"
}
```

The example order number, product values, and timestamps are illustrative.

Possible error scenarios:

| Status | Scenario |
|---|---|
| 400 Bad Request | Invalid request or duplicate product IDs |
| 401 Unauthorized | Missing or invalid authentication |
| 404 Not Found | Requested product does not exist or is unavailable |
| 409 Conflict | Insufficient product stock |
| 503 Service Unavailable | Product Service is unavailable |

### 5.2 Get My Orders

Retrieves orders belonging to the authenticated user.

- **Method:** `GET`
- **Endpoint:** `/api/orders/my-orders`
- **Authorization:** USER or ADMIN
- **Success Status:** `200 OK`

Example:

```http
GET /api/orders/my-orders
```

The returned orders are scoped to the authenticated user's email.

### 5.3 Get Order by ID

Retrieves an order using its ID.

- **Method:** `GET`
- **Endpoint:** `/api/orders/{id}`
- **Authorization:** USER or ADMIN
- **Success Status:** `200 OK`

Example:

```http
GET /api/orders/1
```

Users can retrieve only their own orders. Access to another user's order is restricted.

### 5.4 Get Order by Order Number

Retrieves an order using its order number.

- **Method:** `GET`
- **Endpoint:** `/api/orders/number/{orderNumber}`
- **Authorization:** USER or ADMIN
- **Success Status:** `200 OK`

Example:

```http
GET /api/orders/number/ORD-EXAMPLE
```

The authenticated user can retrieve only their own order.

### 5.5 Update Order Status

Updates the status of an existing order.

- **Method:** `PATCH`
- **Endpoint:** `/api/orders/{id}/status`
- **Authorization:** ADMIN
- **Success Status:** As defined by the controller response.

Request Body:

```json
{
  "status": "CONFIRMED"
}
```

The `status` field is required.

Supported order statuses:

| Status | Description |
|---|---|
| PENDING | Order has been created |
| CONFIRMED | Order has been confirmed |
| PROCESSING | Order is being processed |
| SHIPPED | Order has been shipped |
| DELIVERED | Order has been delivered |
| CANCELLED | Order has been cancelled |

## 6. User Service APIs

**Base Path:** `/api/users`

User Service handles user registration, authentication, and profile management.

### 6.1 Register User

Registers a new user.

- **Method:** `POST`
- **Endpoint:** `/api/users/register`
- **Authorization:** Public
- **Success Status:** `201 Created`

Request Body:

```json
{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "Password@123"
}
```

Field descriptions:

| Field | Type | Validation |
|---|---|---|
| name | String | Required, maximum 100 characters |
| email | String | Required, valid email, maximum 150 characters |
| password | String | Minimum 8 and maximum 72 characters |

Response:

```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@example.com",
  "roles": [
    "USER"
  ],
  "createdAt": "2026-12-04T10:30:00"
}
```

### 6.2 Login User

Authenticates a registered user and generates a JWT access token.

- **Method:** `POST`
- **Endpoint:** `/api/users/login`
- **Authorization:** Public
- **Success Status:** `200 OK`

Request Body:

```json
{
  "email": "john@example.com",
  "password": "Password@123"
}
```

Response:

```json
{
  "accessToken": "<jwt_access_token>",
  "tokenType": "Bearer",
  "expiresIn": 3600000,
  "user": {
    "id": 1,
    "name": "John Doe",
    "email": "john@example.com",
    "roles": [
      "USER"
    ],
    "createdAt": "2026-12-04T10:30:00"
  }
}
```

The configured JWT expiration is 3,600,000 milliseconds (1 hour).

### 6.3 Get Current User Profile

Retrieves the profile of the currently authenticated user.

- **Method:** `GET`
- **Endpoint:** `/api/users/me`
- **Authorization:** Authenticated user
- **Success Status:** `200 OK`

Example:

```http
GET /api/users/me
```

Required header:

```http
Authorization: Bearer <access_token>
```

Response:

```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@example.com",
  "roles": [
    "USER"
  ],
  "createdAt": "2026-12-04T10:30:00"
}
```

### 6.4 Get All Users

Retrieves the list of registered users.

- **Method:** `GET`
- **Endpoint:** `/api/users`
- **Authorization:** ADMIN
- **Success Status:** `200 OK`

Example:

```http
GET /api/users
```

## 7. API Authorization Summary

The following table summarizes the external API access rules enforced by the application.

| Endpoint | Method | Access |
|---|---|---|
| `/api/users/register` | POST | Public |
| `/api/users/login` | POST | Public |
| `/api/users/me` | GET | Authenticated |
| `/api/users` | GET | ADMIN |
| `/api/products` | GET | Public |
| `/api/products/page` | GET | Public |
| `/api/products/{id}` | GET | Public |
| `/api/products/category/{category}` | GET | Public |
| `/api/products` | POST | ADMIN |
| `/api/products/{id}` | PUT | ADMIN |
| `/api/products/{id}` | DELETE | ADMIN |
| `/api/orders` | POST | Authenticated |
| `/api/orders/my-orders` | GET | Authenticated |
| `/api/orders/{id}` | GET | Authenticated |
| `/api/orders/number/{orderNumber}` | GET | Authenticated |
| `/api/orders/{id}/status` | PATCH | ADMIN |

## 8. Common HTTP Status Codes

| HTTP Status | Meaning |
|---|---|
| 200 OK | Request completed successfully |
| 201 Created | Resource created successfully |
| 204 No Content | Request completed without a response body |
| 400 Bad Request | Invalid request or validation failure |
| 401 Unauthorized | Authentication is required or invalid |
| 403 Forbidden | Authenticated user does not have permission |
| 404 Not Found | Requested resource does not exist |
| 409 Conflict | Request conflicts with the current resource state |
| 500 Internal Server Error | Unexpected server-side error |
| 503 Service Unavailable | Required downstream service is unavailable |

The actual error response body depends on the exception handling configured in the application.

## 9. API Documentation and Testing

The application includes Swagger/OpenAPI support for interactive API exploration.

Swagger UI is available at:

| Service | Swagger UI |
|---|---|
| Product Service | `http://localhost:8081/swagger-ui/index.html` |
| Order Service | `http://localhost:8082/swagger-ui/index.html` |
| User Service | `http://localhost:8083/swagger-ui/index.html` |

For testing, use the Postman collection and environment files provided in the `postman/` directory once they are added.

## 10. Important Implementation Notes

- All external requests should use the API Gateway at port `8080`.
- JWT authentication is used for protected user and order operations.
- Product write operations require ADMIN authorization.
- Order ownership is checked against the authenticated user's identity.
- Order Service communicates with Product Service using OpenFeign.
- Product inventory is reserved during order creation.
- Product Service exposes internal inventory operations protected by an internal API key.
- Product information is stored as a snapshot in order items, preserving the product name and price at the time of purchase.
- Each business service maintains its own database.
