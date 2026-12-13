# MarketFlow

MarketFlow is a microservices-based stock trading platform built with Java and Spring Boot. It supports user registration and login, live market prices, buy/sell order execution, portfolio updates, and event-driven notifications.

## Architecture

| Service | Port | Responsibility |
| --- | --- | --- |
| API Gateway | 8080 | JWT authentication and route forwarding |
| User Service | 8081 | Accounts, authentication, and wallet balances |
| Market Data Service | 8082 | Stock prices, Redis caching, and WebSocket updates |
| Order Service | 8083 | Order placement and execution |
| Portfolio Service | 8084 | Holdings and portfolio calculations |
| Notification Service | 8085 | Kafka-driven order and registration notifications |

Infrastructure:

- MySQL 8 for persistent data
- Redis for market-price caching
- Apache Kafka in KRaft mode for inter-service events
- Spring WebSocket/STOMP for real-time prices

## Prerequisites

- Java 17
- Docker Desktop
- Maven Wrapper included with each service

## Quick Start

### 1. Start infrastructure

From the repository root:

```powershell
docker compose up -d
```

This starts MySQL on port `3306`, Redis on `6379`, and Kafka on `9092`.

### 2. Configure the environment

Set the database credentials and JWT secret in each service terminal. Use the database name for the service being started:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "root"
$env:JWT_SECRET_KEY = "<a-long-random-secret-key>"

# User service
$env:DB_URL = "jdbc:mysql://localhost:3306/stock_userdb?createDatabaseIfNotExist=true"

# Use the matching URL in each JPA service terminal:
# Market Data: stock_marketdb
# Order:       stock_orderdb
# Portfolio:   stock_portfoliodb
```

For development, you can pass `--spring.profiles.active=dev` to use the development configuration. Update the database password in `application-dev.yaml` if it differs from your local MySQL installation.

### 3. Start the services

Open a separate PowerShell terminal for each service:

```powershell
cd api-gateway
.\mvnw.cmd spring-boot:run
```

```powershell
cd user-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd market-data-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd order-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd portfolio-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd notification-service
.\mvnw.cmd spring-boot:run
```

The API Gateway is available at `http://localhost:8080`.

## API Overview

All external routes pass through the API Gateway.

### Authentication

```http
POST /api/v1/users/register
Content-Type: application/json

{
  "email": "trader@example.com",
  "password": "password123",
  "firstName": "Alex",
  "lastName": "Trader",
  "initialDeposit": 10000
}
```

```http
POST /api/v1/users/login
Content-Type: application/json

{
  "email": "trader@example.com",
  "password": "password123"
}
```

Use the returned JWT as a bearer token for protected routes.

### Market Data

- `GET /api/v1/market-data/stocks`
- `GET /api/v1/market-data/stocks/list`
- `GET /api/v1/market-data/stocks/{symbol}`

Connect to the market WebSocket endpoint through SockJS:

```text
ws://localhost:8080/ws
```

Subscribe to `/topic/price/{symbol}` for real-time symbol prices.

### Orders

```http
POST /api/v1/orders
Authorization: Bearer <jwt>
Content-Type: application/json

{
  "symbol": "AAPL",
  "type": "BUY",
  "quantity": 10
}
```

- `GET /api/v1/orders/my-orders`
- `GET /api/v1/orders/{orderId}`

Supported order types are `BUY` and `SELL`.

### Portfolio and User Profile

- `GET /api/v1/portfolio/my-portfolio`
- `GET /api/v1/users/my-profile`
- `POST /api/v1/users/{userId}/funds/add?amount=1000`
- `POST /api/v1/users/{userId}/funds/deduct?amount=1000`
- `POST /api/v1/users/{userId}/funds/credit?amount=1000`

## Kafka Events

| Topic | Consumers | Purpose |
| --- | --- | --- |
| `user.registered` | Notification Service | Welcome notification |
| `order.executed` | Portfolio and Notification Services | Update holdings and notify the user |
| `order.failed` | Notification Service | Notify the user of a failed order |

## Testing

Run tests for one service:

```powershell
cd <service-directory>
.\mvnw.cmd test
```

Run tests for all services from PowerShell:

```powershell
Get-ChildItem -Directory |
  Where-Object { Test-Path (Join-Path $_.FullName "pom.xml") } |
  ForEach-Object { Push-Location $_.FullName; .\mvnw.cmd test; Pop-Location }
```
