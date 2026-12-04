# Database Setup

## 1. Prerequisites

- MySQL Server installed and running.
- MySQL command-line client or MySQL Workbench.
- Database credentials configured for the application.

Default MySQL connection:

```text
Host: localhost
Port: 3306
Username: root
```

## 2. Database Structure

The application uses three independent MySQL databases.

| Database | Service | Main Tables |
|---|---|---|
| product_db | Product Service | products |
| order_db | Order Service | orders, order_items |
| user_db | User Service | users, roles, user_roles |

Each business service manages its own database.

## 3. Execute SQL Scripts

Run the scripts from the project root directory.

```bash
mysql -u root -p < database/product-db.sql

mysql -u root -p < database/order-db.sql

mysql -u root -p < database/user-db.sql
```

Enter the MySQL password when prompted.

Alternatively, open each SQL file in MySQL Workbench and execute it.

## 4. Configure Database Credentials

The services read database settings from the centralized Config Server configuration.

Configure these environment variables before starting the services:

```bash
export DB_USERNAME=root
export DB_PASSWORD=your_mysql_password
```

Optional database URL overrides:

```bash
export DB_URL="jdbc:mysql://localhost:3306/product_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"

export ORDER_DB_URL="jdbc:mysql://localhost:3306/order_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"

export USER_DB_URL="jdbc:mysql://localhost:3306/user_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
```

## 5. Verify Database Creation

Connect to MySQL:

```bash
mysql -u root -p
```

List databases:

```sql
SHOW DATABASES;
```

Check the tables:

```sql
USE product_db;
SHOW TABLES;

USE order_db;
SHOW TABLES;

USE user_db;
SHOW TABLES;
```

## 6. Hibernate Configuration

The application uses Spring Data JPA and Hibernate.

The current configuration uses:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: update
```

Hibernate can update the database schema based on entity mappings when the services start.

The SQL scripts provide the initial database and table structure. Hibernate remains responsible for schema updates during application execution.

