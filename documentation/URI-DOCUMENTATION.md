# URI Documentation

## 1. Overview

This document provides a quick reference for all external REST API endpoints exposed by the Product Management Microservices POC.

**Base URL:**

```text
http://localhost:8080
```

All endpoints listed below are accessed through the API Gateway.

## 2. Product Service

**Base Path:** `/api/products`

| # | HTTP Method | URI | Access | Description |
|---|---|---|---|---|
| 1 | POST | `/api/products` | ADMIN | Create a product |
| 2 | GET | `/api/products` | Public | Retrieve all active products |
| 3 | GET | `/api/products/page` | Public | Retrieve products with pagination and filtering |
| 4 | GET | `/api/products/{id}` | Public | Retrieve product by ID |
| 5 | GET | `/api/products/category/{category}` | Public | Retrieve products by category |
| 6 | PUT | `/api/products/{id}` | ADMIN | Update an existing product |
| 7 | DELETE | `/api/products/{id}` | ADMIN | Soft-delete a product |

### Query Parameters

**Endpoint:** `GET /api/products/page`

| Parameter | Type | Default | Description |
|---|---|---|---|
| page | Integer | 0 | Page number |
| size | Integer | 10 | Number of products per page |
| sortBy | String | id | Field used for sorting |
| direction | String | ASC | Sorting direction |
| search | String | Optional | Search term |
| category | String | Optional | Product category |

Example:

```http
GET http://localhost:8080/api/products/page?page=0&size=10&sortBy=price&direction=DESC
```

### Request Body References

**Create Product – POST `/api/products`**

```json
{
  "name": "Laptop",
  "description": "Business laptop",
  "price": 55000.00,
  "stockQuantity": 20,
  "category": "Electronics"
}
```

**Update Product – PUT `/api/products/{id}`**

Uses the same request structure as product creation.

## 3. Order Service

**Base Path:** `/api/orders`

| # | HTTP Method | URI | Access | Description |
|---|---|---|---|---|
| 1 | POST | `/api/orders` | Authenticated | Create a new order |
| 2 | GET | `/api/orders/my-orders` | Authenticated | Retrieve current user's orders |
| 3 | GET | `/api/orders/{id}` | Authenticated | Retrieve order by ID |
| 4 | GET | `/api/orders/number/{orderNumber}` | Authenticated | Retrieve order by order number |
| 5 | PATCH | `/api/orders/{id}/status` | ADMIN | Update order status |

### Request Body References

**Create Order – POST `/api/orders`**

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

**Update Order Status – PATCH `/api/orders/{id}/status`**

```json
{
  "status": "CONFIRMED"
}
```

Supported order statuses:

```text
PENDING
CONFIRMED
PROCESSING
SHIPPED
DELIVERED
CANCELLED
```

## 4. User Service

**Base Path:** `/api/users`

| # | HTTP Method | URI | Access | Description |
|---|---|---|---|---|
| 1 | POST | `/api/users/register` | Public | Register a new user |
| 2 | POST | `/api/users/login` | Public | Authenticate user and generate JWT |
| 3 | GET | `/api/users/me` | Authenticated | Retrieve current user's profile |
| 4 | GET | `/api/users` | ADMIN | Retrieve all registered users |

### Request Body References

**Register User – POST `/api/users/register`**

```json
{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "Password@123"
}
```

**Login User – POST `/api/users/login`**

```json
{
  "email": "john@example.com",
  "password": "Password@123"
}
```

## 5. Authentication Header

All protected endpoints require a valid JWT access token.

```http
Authorization: Bearer <access_token>
```

The token is obtained from:

```http
POST /api/users/login
```

Public endpoints do not require a JWT.

## 6. Internal Service Endpoints

These endpoints are used for communication between Order Service and Product Service. They are not intended for direct external client access through the API Gateway.

**Product Service Internal Base Path:** `/internal/products`

| # | HTTP Method | URI | Description |
|---|---|---|---|
| 1 | GET | `/internal/products/{id}` | Retrieve product details for order processing |
| 2 | POST | `/internal/products/{id}/reserve` | Reserve product inventory |
| 3 | POST | `/internal/products/{id}/release` | Release previously reserved inventory |

Internal requests require the following header:

```http
X-Internal-API-Key: <internal_service_key>
```

## 7. Infrastructure and Monitoring URLs

| Component | URL | Description |
|---|---|---|
| API Gateway | `http://localhost:8080` | External API entry point |
| Eureka Server | `http://localhost:8761` | Service discovery dashboard |
| Config Server | `http://localhost:8888` | Centralized configuration |
| Zipkin | `http://localhost:9411` | Distributed tracing dashboard |
| Product Service Health | `http://localhost:8081/actuator/health` | Product Service health |
| Order Service Health | `http://localhost:8082/actuator/health` | Order Service health |
| User Service Health | `http://localhost:8083/actuator/health` | User Service health |
| Gateway Health | `http://localhost:8080/actuator/health` | Gateway health |

## 8. Swagger UI URLs

| Service | Swagger UI URL |
|---|---|
| Product Service | `http://localhost:8081/swagger-ui/index.html` |
| Order Service | `http://localhost:8082/swagger-ui/index.html` |
| User Service | `http://localhost:8083/swagger-ui/index.html` |

## 9. HTTP Status Code Reference

| Status Code | Description |
|---|---|
| 200 | Successful request |
| 201 | Resource created |
| 204 | Successful request with no response body |
| 400 | Bad request or validation failure |
| 401 | Authentication required or invalid |
| 403 | Access forbidden |
| 404 | Resource not found |
| 409 | Resource conflict |
| 500 | Internal server error |
| 503 | Service unavailable |

## 10. Notes

- Use `http://localhost:8080` as the base URL for external API requests.
- Replace path variables such as `{id}`, `{category}`, and `{orderNumber}` with actual values.
- Use a valid JWT for authenticated endpoints.
- ADMIN endpoints require a user with the ADMIN role.
- Internal Product Service endpoints are intended for Order Service communication.
- For detailed request/response structures and validation rules, refer to `documentation/API-DOCUMENTATION.md`.