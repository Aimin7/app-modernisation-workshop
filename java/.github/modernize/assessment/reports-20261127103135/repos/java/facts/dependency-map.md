# Dependency Map

The `assets-manager` Maven project contains 18 declared dependency entries across its `web` and `worker` modules: 11 unique non-test artifacts and one unique test artifact.

## Dependencies

```mermaid
flowchart LR
    App["assets-manager"]
    BootParent["Spring Boot parent BOM 2.7.18"]
    AwsManagement["AWS SDK S3 version property 2.25.13"]

    subgraph Web["Web Frameworks"]
        Thymeleaf["Spring Boot Thymeleaf (web) v2.7.18"]
        SpringWeb["Spring Boot Web (web) v2.7.18"]
        SpringCore["Spring Boot Starter (worker) v2.7.18"]
    end
    subgraph Database["Database and ORM"]
        Jpa["Spring Boot Data JPA (web, worker) v2.7.18"]
        PostgreSQL["PostgreSQL JDBC (web, worker, runtime) managed by BOM"]
    end
    subgraph Messaging["Messaging"]
        Amqp["Spring Boot AMQP (web, worker) v2.7.18"]
    end
    subgraph Storage["Cloud Storage"]
        S3["AWS SDK S3 (web, worker) v2.25.13"]
    end
    subgraph Utilities["Utilities"]
        Lombok["Lombok (web, worker) managed by BOM"]
        Devtools["Spring Boot DevTools (web, runtime) v2.7.18"]
        ConfigProcessor["Spring Boot Configuration Processor (web) v2.7.18"]
        Jackson["Jackson Databind (worker) managed by BOM"]
    end

    App -->|"web"| Web
    App -->|"database"| Database
    App -->|"messaging"| Messaging
    App -->|"object storage"| Storage
    App -->|"utilities"| Utilities
    BootParent -.-> Thymeleaf
    BootParent -.-> SpringWeb
    BootParent -.-> SpringCore
    BootParent -.-> Jpa
    BootParent -.-> PostgreSQL
    BootParent -.-> Amqp
    BootParent -.-> Lombok
    BootParent -.-> Devtools
    BootParent -.-> ConfigProcessor
    BootParent -.-> Jackson
    AwsManagement -.-> S3
```

### Dependency Summary

| Category | Count | Key Libraries | Notes |
|---|---:|---|---|
| Web Frameworks | 3 | Spring Boot Thymeleaf, Web, Starter 2.7.18 | Thymeleaf and Web are used by `web`; the base starter is used by `worker`. |
| Database and ORM | 2 | Spring Boot Data JPA 2.7.18, PostgreSQL JDBC | Both modules declare both dependencies; PostgreSQL is runtime-scoped. |
| Messaging | 1 | Spring Boot AMQP 2.7.18 | Declared by both modules. |
| Cloud Storage | 1 | AWS SDK S3 2.25.13 | Declared by both modules and managed through module dependency management. |
| Utilities | 4 | Lombok, Spring Boot DevTools, Configuration Processor, Jackson Databind | Lombok is shared; DevTools and the configuration processor are web-only; Jackson Databind is worker-only. |

### Version & Compatibility Risks

Spring Boot 2.7.18 is the final 2.7 release and is outside the community open-source support period. The project targets Java 8; moving to Spring Boot 3 requires Java 17 or newer and includes the `javax` to `jakarta` namespace migration. Spring Boot manages versions for dependencies without explicit versions, while AWS SDK S3 is pinned to 2.25.13; there are no lockfiles to record a fully resolved dependency set.

### Notable Observations

- Both modules repeat the same declarations for AMQP, S3, Lombok, JPA, and PostgreSQL; the diagram shows these shared artifacts once.
- Spring Boot parent management supplies versions for most dependencies; only S3 has an explicit module-level managed version.
- The project declares no direct logging, security, or observability dependencies; transitive dependencies are not expanded in this map.

## Test Dependencies

| Framework | Version | Notes |
|---|---|---|
| Spring Boot Starter Test | 2.7.18 | Declared with test scope in both modules; provides the Spring Boot-managed test stack. |

Total test-scope dependencies: 2 declarations (1 unique artifact).

Both modules use the Spring Boot test starter. No lockfile or dependency tree was present to enumerate the resolved versions of its transitive test libraries.
