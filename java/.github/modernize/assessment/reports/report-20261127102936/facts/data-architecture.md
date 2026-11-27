# Data Architecture & Persistence Layer

The data layer uses PostgreSQL with Spring Data JPA and Hibernate. The web and worker modules each define a mapping for the same `ImageMetadata` table; no entity relationships are defined.

## Database Configuration

| Service/Module | DB Type | Profile | Driver | Connection | Migration Tool |
|---|---|---|---|---|---|
| `assets-manager-web` | PostgreSQL | Default (no profile-specific datasource configuration found) | `org.postgresql:postgresql` (runtime) | `jdbc:postgresql://localhost:5432/assets_manager`; HikariCP is provided by Spring Boot defaults, with no pool overrides found | None found; Hibernate updates the schema automatically |
| `assets-manager-worker` | PostgreSQL | Default (no profile-specific datasource configuration found) | `org.postgresql:postgresql` (runtime) | `jdbc:postgresql://localhost:5432/assets_manager`; HikariCP is provided by Spring Boot defaults, with no pool overrides found | None found; Hibernate updates the schema automatically |

Both modules target the same database. No SQL initialization or seed data files were found. See `configuration-inventory.md` for the full configuration property inventory.

## Data Ownership per Service

| Service | Tables Owned | ORM Framework | Caching | Notes |
|---|---|---|---|---|
| `assets-manager-web` | `ImageMetadata` (implicitly named table) | Spring Data JPA / Hibernate | None found | Owns metadata creation and deletion; shares the table with the worker |
| `assets-manager-worker` | `ImageMetadata` (implicitly named table) | Spring Data JPA / Hibernate | None found | Maps the same table and updates thumbnail metadata |

## Entity Model

`ImageMetadata` is mapped independently in `web/src/main/java/com/microsoft/migration/assets/model/ImageMetadata.java` and `worker/src/main/java/com/microsoft/migration/assets/worker/model/ImageMetadata.java`. Both mappings declare a string ID and the same metadata fields. The table name is not explicit and is derived by the Hibernate naming strategy. There are no mapped entity relationships.

`S3StorageItem` and `ImageProcessingMessage` are transfer objects, not persisted entities. Image files and thumbnails are stored in S3, not represented as database entities.

```mermaid
erDiagram
    %% The web and worker modules both map this shared entity
    ImageMetadata {
        string Id PK
        string Filename
        string ContentType
        long Size
        string S3Key
        string S3Url
        string ThumbnailKey
        string ThumbnailUrl
        datetime UploadedAt
        datetime LastModified
    }
```

The entity lifecycle callbacks set `uploadedAt` and `lastModified` on insert and refresh `lastModified` on update. No service-level `@Transactional` annotation was found; repository operations use Spring Data JPA transaction behavior.

## Key Repository Methods

| Service | Repository | Notable Methods | Purpose |
|---|---|---|---|
| `assets-manager-web` | `ImageMetadataRepository` — `ImageMetadata`, `String` ID; `web/src/main/java/com/microsoft/migration/assets/repository/ImageMetadataRepository.java` | No custom methods | Inherited `JpaRepository` CRUD operations are used. The service calls `findAll()` and filters results in memory to match S3 keys. |
| `assets-manager-worker` | `ImageMetadataRepository` — `ImageMetadata`, `String` ID; `worker/src/main/java/com/microsoft/migration/assets/worker/repository/ImageMetadataRepository.java` | No custom methods | Inherited `JpaRepository` CRUD operations are used. The worker calls `findAll()` and filters in memory to locate and update thumbnail metadata. |

## Caching Strategy

No application cache provider, cache annotations, cache regions, TTL, or Hibernate second-level cache configuration were found. Repository reads use the database directly; no explicit caching pattern or rationale is configured.

## Data Ownership Boundaries

The web and worker modules use one PostgreSQL database and map the same `ImageMetadata` table, rather than maintaining isolated stores. This creates a shared data boundary with direct database access from both modules. The web module creates metadata and reads or deletes it; the worker reads and updates thumbnail fields. There is no separate read model or evident CQRS arrangement.

RabbitMQ messages carry the object key, content type, storage type, and size to the worker. The worker accesses the image in S3 and then updates the shared metadata row. The message exchange is not an outbox pattern; no outbox or migration-managed schema was found.

### Data Classification & Sensitivity

| Entity | Sensitive Fields | Classification (PII/PHI/PCI/None) | Controls in Place |
|---|---|---|---|
| `ImageMetadata` | `filename`, `s3Key`, and `s3Url` may expose identifying names or object identifiers; image contents reside in S3 | Potential PII; no explicit PHI or PCI fields identified | No field-level encryption or masking is evident in the entity or application configuration. Encryption-at-rest controls for PostgreSQL and S3 are not established by the available project configuration. |
