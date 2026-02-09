# Gitty Backend API

REST API service for the Gitty web application. Handles user-facing operations including repository management, user profiles, and collaboration features.

## Tech Stack

- **Java 21** with **Spring Boot 3.2**
- **Spring Data JPA** for database access
- **PostgreSQL 16** database
- **SpiceDB** Java client for authorization checks
- **JGit** for Git repository operations
- **Lombok** for reducing boilerplate

## Configuration

Configuration is managed via `src/main/resources/application.yml` with environment variable overrides:

| Variable                    | Default                                      | Description          |
|-----------------------------|----------------------------------------------|----------------------|
| `SPRING_DATASOURCE_URL`    | `jdbc:postgresql://localhost:5432/gitty`      | Database URL         |
| `SPRING_DATASOURCE_USERNAME` | `gitty`                                     | Database username    |
| `SPRING_DATASOURCE_PASSWORD` | `gitty_dev_password`                        | Database password    |
| `SPICEDB_ENDPOINT`         | -                                            | SpiceDB gRPC address |
| `SPICEDB_PRESHARED_KEY`    | -                                            | SpiceDB auth key     |

## API Endpoints

- `GET /api/health` - Service health check
- `GET /actuator/health` - Spring Boot actuator health

## Development

The service runs on port **8080** by default. In Docker Compose, source code is volume-mounted for development convenience.

```bash
# Build locally (requires Java 21 and Maven)
mvn clean package

# Run locally
java -jar target/backend-api-0.1.0-SNAPSHOT.jar

# Run tests
mvn test
```
