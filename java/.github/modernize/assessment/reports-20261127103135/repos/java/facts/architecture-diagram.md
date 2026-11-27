# Architecture Diagram

The Assets Manager is a Java 8, Spring Boot application split into a server-rendered web module and an asynchronous image-processing worker. Both modules use profile-based storage adapters and share PostgreSQL metadata and RabbitMQ messaging.

## Application Architecture

```mermaid
flowchart TD
    subgraph Client["Client Layer"]
        Browser["Web Browser"]
    end
    subgraph Web["Web Module - Spring Boot 2.7.18"]
        MVC["Spring MVC Controllers"]
        Views["Thymeleaf Views"]
        Storage["Storage Service"]
    end
    subgraph Worker["Worker Module - Spring Boot 2.7.18"]
        Listener["RabbitMQ Image Processing Listener"]
        Thumbnail["Thumbnail Processing"]
    end
    subgraph Data["Data and Storage"]
        JPA["Spring Data JPA and Hibernate"]
        DB[("PostgreSQL")]
        Local[("Local File System")]
        S3[("AWS S3")]
    end
    subgraph Messaging["Messaging"]
        Rabbit[("RabbitMQ image-processing queue")]
    end

    Browser -->|"HTTP requests"| MVC
    MVC -->|"renders pages"| Views
    MVC -->|"file operations"| Storage
    Storage -->|"local profile"| Local
    Storage -->|"default non-dev profile"| S3
    Storage -->|"stores metadata"| JPA
    JPA -->|"SQL persistence"| DB
    Storage -->|"publishes image processing message"| Rabbit
    Rabbit -->|"delivers message"| Listener
    Listener -->|"generates thumbnails"| Thumbnail
    Thumbnail -->|"dev profile"| Local
    Thumbnail -->|"non-dev profile"| S3
    Thumbnail -->|"updates image metadata"| JPA
```

### Technology Stack Summary

| Layer | Technology | Version | Purpose |
|---|---|---|---|
| Runtime | Java | 8 | Application runtime |
| Application framework | Spring Boot | 2.7.18 | Bootstraps the web and worker modules |
| Presentation | Spring MVC and Thymeleaf | Spring Boot managed | Server-rendered file listing, upload, viewing, and deletion |
| Messaging | Spring AMQP and RabbitMQ | Spring Boot managed; broker version not specified | Asynchronous image-processing messages |
| Persistence | Spring Data JPA, Hibernate, and PostgreSQL JDBC driver | Spring Boot managed; PostgreSQL version not specified | Persists image metadata |
| Object storage | AWS SDK for Java v2 S3 client | 2.25.13 | Stores originals and generated thumbnails in S3 |
| Local storage | Java NIO file system APIs | Java 8 | Stores files locally when the `dev` profile is active |

### Data Storage & External Services

PostgreSQL stores image metadata in both modules. AWS S3 stores original files and thumbnails outside the `dev` profile; the `dev` profile instead uses a local directory whose default is `../storage`. RabbitMQ carries messages on the durable `image-processing` queue from the web module to the worker. The worker uses the message's storage type to process only files for its active storage adapter.

### Key Architectural Decisions

- The Maven multi-module build separates the server-rendered web application from the independently runnable background worker.
- Storage is selected by Spring profile: local file-system adapters are active in `dev`, while S3 adapters are active otherwise.
- Image processing is asynchronous; RabbitMQ messages decouple uploads from thumbnail generation.

## Component Relationships

```mermaid
flowchart LR
    subgraph Presentation["Presentation"]
        HomeCtrl["HomeController"]
        S3Ctrl["S3Controller"]
    end
    subgraph WebLogic["Web Storage Logic"]
        StorageApi["StorageService"]
        LocalStorage["LocalFileStorageService"]
        S3Storage["AwsS3Service"]
    end
    subgraph WorkerLogic["Worker Processing"]
        Processor["AbstractFileProcessingService"]
        LocalProcessor["LocalFileProcessingService"]
        S3Processor["S3FileProcessingService"]
    end
    subgraph DataAccess["Data Access"]
        WebRepo["Web ImageMetadataRepository"]
        WorkerRepo["Worker ImageMetadataRepository"]
    end
    subgraph Infrastructure["Infrastructure and Cross Cutting"]
        WebMvc["WebMvcConfig"]
        WebRabbit["Web RabbitConfig"]
        WorkerRabbit["Worker RabbitConfig"]
    end

    HomeCtrl -->|"redirects to storage page"| S3Ctrl
    S3Ctrl -->|"delegates storage operations"| StorageApi
    StorageApi -.->|"implemented by"| LocalStorage
    StorageApi -.->|"implemented by"| S3Storage
    LocalStorage -->|"publishes processing message"| Processor
    S3Storage -->|"publishes processing message"| Processor
    Processor -.->|"extended by"| LocalProcessor
    Processor -.->|"extended by"| S3Processor
    S3Storage -->|"saves metadata"| WebRepo
    S3Processor -->|"updates thumbnail metadata"| WorkerRepo
    WebRabbit -->|"configures image message queue"| Processor
    WorkerRabbit -->|"configures message listener"| Processor
    WebMvc -.->|"intercepts storage requests"| S3Ctrl
```

### Component Inventory

| Component | Layer | Type | Responsibility |
|---|---|---|---|
| HomeController | Presentation | Spring MVC controller | Redirects the root request to the storage page |
| S3Controller | Presentation | Spring MVC controller | Handles file listing, upload, viewing, and deletion requests |
| StorageService | Web Storage Logic | Service interface | Defines the storage operations used by the web controller |
| LocalFileStorageService | Web Storage Logic | Profile-specific service | Stores and retrieves files in the local file system and publishes processing messages |
| AwsS3Service | Web Storage Logic | Profile-specific service | Stores and retrieves S3 objects, persists metadata, and publishes processing messages |
| AbstractFileProcessingService | Worker Processing | RabbitMQ listener and abstract service | Consumes image messages and coordinates thumbnail generation and acknowledgements |
| LocalFileProcessingService | Worker Processing | Profile-specific service | Processes local files and writes thumbnails to the local file system |
| S3FileProcessingService | Worker Processing | Profile-specific service | Downloads S3 originals, uploads thumbnails, and updates metadata |
| Web ImageMetadataRepository | Data Access | Spring Data JPA repository | Persists image metadata for the web module |
| Worker ImageMetadataRepository | Data Access | Spring Data JPA repository | Updates image metadata after worker processing |
| Web RabbitConfig | Infrastructure | Spring configuration | Declares the durable image queue, JSON converter, and manual acknowledgements |
| Worker RabbitConfig | Infrastructure | Spring configuration | Declares the durable image queue, JSON converter, and manual acknowledgements |
| WebMvcConfig | Infrastructure | Spring MVC configuration | Configures static resource caching and file-operation request logging |
