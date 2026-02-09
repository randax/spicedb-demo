# Gitty Backend Git

Git protocol server for the Gitty platform. Handles Git operations (clone, push, pull) with SpiceDB authorization checks on every operation.

## Tech Stack

- **Java 21** with **Spring Boot 3.2**
- **JGit 6.8** for Git protocol implementation
- **Spring Data JPA** for database access
- **PostgreSQL 16** database
- **SpiceDB** Java client for authorization checks
- **Lombok** for reducing boilerplate

## Configuration

Configuration is managed via `src/main/resources/application.yml` with environment variable overrides:

| Variable                    | Default                                      | Description              |
|-----------------------------|----------------------------------------------|--------------------------|
| `SPRING_DATASOURCE_URL`    | `jdbc:postgresql://localhost:5432/gitty`      | Database URL             |
| `SPRING_DATASOURCE_USERNAME` | `gitty`                                     | Database username        |
| `SPRING_DATASOURCE_PASSWORD` | `gitty_dev_password`                        | Database password        |
| `SPICEDB_ENDPOINT`         | -                                            | SpiceDB gRPC address     |
| `SPICEDB_PRESHARED_KEY`    | -                                            | SpiceDB auth key         |
| `GIT_REPO_PATH`            | `/var/gitty/repos`                           | Git repository storage   |

## API Endpoints

- `GET /api/health` - Service health check
- `GET /actuator/health` - Spring Boot actuator health

## Development

The service runs on port **8081** by default. Git repositories are stored in a Docker volume at `/var/gitty/repos`.

```bash
# Build locally (requires Java 21 and Maven)
mvn clean package

# Run locally
java -jar target/backend-git-0.1.0-SNAPSHOT.jar

# Run tests
mvn test
```
