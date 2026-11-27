# API & Service Communication Contracts

The application exposes seven browser-oriented HTTP endpoints from the web module and uses RabbitMQ for asynchronous image-processing work. It has no gateway or inter-service HTTP API.

## Service Catalog

| Service | Port | Category | Purpose |
|---|---:|---|---|
| `assets-manager-web` (`web` Maven module) | 8080 (Spring Boot default; not explicitly configured) | API Layer | Serves the storage UI, file operations, and publishes image-processing messages. Uses Spring MVC, Thymeleaf, Spring AMQP, Spring Data JPA, and AWS SDK for S3. |
| `assets-manager-worker` (`worker` Maven module) | None (non-web process) | Business | Consumes image-processing messages and generates thumbnails. Uses Spring AMQP, Spring Data JPA, and AWS SDK for S3. |

RabbitMQ, PostgreSQL, and Amazon S3 are external dependencies, not independently deployable project modules. No Compose or Kubernetes service definitions were found.

## API Endpoints Inventory

All endpoints belong to `assets-manager-web`; no URL, header, or query-based API versioning was found.

| Service | Method | Path | Request Type | Response Type |
|---|---|---|---|---|
| `assets-manager-web` (`HomeController`) | GET | `/` | None | 302 redirect to `/storage` |
| `assets-manager-web` (`S3Controller`) | GET | `/storage` | None | Thymeleaf `list` view; model includes `List<S3StorageItem>` |
| `assets-manager-web` (`S3Controller`) | GET | `/storage/upload` | None | Thymeleaf `upload` view |
| `assets-manager-web` (`S3Controller`) | POST | `/storage/upload` | Multipart form field `file` (`MultipartFile`) | 302 redirect to `/storage` on success or `/storage/upload` on empty file or I/O error |
| `assets-manager-web` (`S3Controller`) | GET | `/storage/view-page/{key}` | Path parameter `key` | Thymeleaf `view` page when found; otherwise 302 redirect to `/storage` |
| `assets-manager-web` (`S3Controller`) | GET | `/storage/view/{key}` | Path parameter `key` | `InputStreamResource` with `application/octet-stream` and 200; 404 on I/O error |
| `assets-manager-web` (`S3Controller`) | POST | `/storage/delete/{key}` | Path parameter `key` | 302 redirect to `/storage` |

The upload and delete handlers report outcomes through redirect flash messages rather than structured HTTP error DTOs.

## Management & Observability Endpoints

| Service | Endpoint | Custom Metrics (if any) |
|---|---|---|
| `assets-manager-web` | None identified; Spring Boot Actuator is not a declared dependency | None identified |
| `assets-manager-worker` | None (non-web process); Spring Boot Actuator is not a declared dependency | None identified |

## DTOs & Contracts

- `S3StorageItem` is the web module's mutable view model used to render the storage listing and object page. It is not a gateway aggregation DTO.
- `ImageProcessingMessage` is the asynchronous RabbitMQ contract shared by web and worker code (separate module-local classes); it uses Lombok `@Data` and is mutable.
- `ImageMetadata` is a mutable persistence entity, not an HTTP request or response DTO. Entity fields and persistence details belong in `data-architecture.md`.
- The application has no API gateway or gateway-level composition DTOs. The HTTP surface primarily returns Thymeleaf views, redirects, or a binary stream rather than JSON DTOs.
- No OpenAPI/Swagger, protobuf, or GraphQL specification was found. RabbitMQ messages use Spring AMQP's `Jackson2JsonMessageConverter`; no custom HTTP serialization configuration was identified.

## Communication Patterns

- **Synchronous:** The web controller calls `StorageService` within the web process. Storage operations call Amazon S3 and PostgreSQL directly; these are synchronous external calls. The worker accesses S3 and PostgreSQL while processing messages.
- **Asynchronous:** Both storage implementations publish `ImageProcessingMessage` JSON messages to the durable RabbitMQ queue `image-processing`. The worker consumes messages, filters by `storageType`, generates a thumbnail, and acknowledges the delivery manually. In the non-`dev` profile it downloads/uploads through S3 and updates matching metadata; in `dev` it reads/writes local files.
- **Acknowledgement and retry:** On processing success, the worker acknowledges the message. On failure it rejects without requeue (`basicNack(..., false, false)`); code comments expect a dead-letter route for delayed retry. No dead-letter exchange, retry queue, delay, or retry policy configuration was found in the project, so retry behavior depends on broker-side configuration. No application-level timeout, circuit breaker, or bulkhead policy was identified. The optional `backup` profile adds a web-module listener to the same queue and acknowledges messages after logging; it is not a configured worker fallback.
- **Discovery and gateway:** No service registry, logical-name discovery, client-side load balancing, or API gateway was identified. RabbitMQ uses the configured broker host; the web and worker do not call each other over HTTP.
- **Startup dependencies:** API operations depend on the configured storage and data services, and uploads also require RabbitMQ. No explicit startup ordering or readiness dependency configuration was found; see `configuration-inventory.md` for startup configuration details, if available.
- **Security posture:** No API authentication or authorization mechanism, Spring Security configuration, or HTTPS/TLS configuration was found. The HTTP endpoints therefore have no application-level access control or transport-security configuration in this project.

## Service Technology Matrix

| Service | Web | Data Access | Discovery | Gateway | Actuator | Cache | Metrics |
|---|---|---|---|---|---|---|---|
| `assets-manager-web` | Spring MVC, Thymeleaf | Spring Data JPA | None | None | None identified | None identified | None identified |
| `assets-manager-worker` | Non-web process | Spring Data JPA | None | None | None identified | None identified | None identified |

## Service Communication Sequence

~~~mermaid
sequenceDiagram
    participant Client
    participant Web as "Assets Manager Web"
    participant Controller as "S3 Controller"
    participant Storage as "Storage Service"
    participant S3 as "Amazon S3"
    participant DB as "PostgreSQL"
    participant Queue as "RabbitMQ image-processing"
    participant Worker as "Assets Manager Worker"

    Client->>Web: POST /storage/upload (MultipartFile)
    Web->>Controller: Route upload request
    Controller->>Storage: uploadObject(file)
    Storage->>S3: Store original (non-dev profile)
    S3-->>Storage: Store result
    Storage-->>Queue: Publish ImageProcessingMessage (JSON, async)
    Storage->>DB: Save ImageMetadata
    Storage-->>Controller: Upload complete
    Controller-->>Client: 302 redirect to /storage
    Queue-->>Worker: Deliver ImageProcessingMessage
    Worker->>Worker: Check storageType
    Worker->>S3: Download original (non-dev profile)
    S3-->>Worker: Original image
    Worker->>Worker: Generate thumbnail
    Worker->>S3: Upload thumbnail
    S3-->>Worker: Thumbnail stored
    Worker->>DB: Update thumbnail metadata
    alt Processing succeeds
        Worker-->>Queue: Manual acknowledgement
    else Processing fails
        Worker-->>Queue: Reject without requeue
        Note over Queue,Worker: Delayed retry depends on broker-side dead-letter configuration; none found in project
    end
~~~
