# Configuration & Externalized Settings Inventory

The project has two Maven modules with one `application.properties` file each, a shared Maven parent, and local/Azure startup scripts. Runtime selection is profile-based; credentials are configured as properties, with no external secret store or centralized configuration service detected.

## Configuration Sources

| Source | Type | Path/Location | Notes |
|---|---|---|---|
| Maven parent | Build and Java target configuration | `pom.xml` | Declares Spring Boot parent, Java version, and `web`/`worker` modules. |
| Web application properties | Spring Boot properties | `web/src/main/resources/application.properties` | Includes AWS S3, RabbitMQ, PostgreSQL, JPA, and multipart settings. Sensitive values are masked below. |
| Worker application properties | Spring Boot properties | `worker/src/main/resources/application.properties` | Includes AWS S3, RabbitMQ, PostgreSQL, and JPA settings. Sensitive values are masked below. |
| Module POMs | Build and dependency configuration | `web/pom.xml`, `worker/pom.xml` | Declare module dependencies and AWS SDK version. |
| Maven Wrapper | Build tool distribution | `.mvn/wrapper/maven-wrapper.properties` | Maven Wrapper 3.3.2 downloads Maven 3.9.9. |
| Local startup scripts | Runtime provisioning and launch | `scripts/startapp.sh`, `scripts/startapp.cmd` | Start PostgreSQL and RabbitMQ containers and launch both modules with the `dev` profile. |
| Azure deployment scripts | Deployment-time configuration | `scripts/deploy-to-azure.sh`, `scripts/deploy-to-azure.cmd` | Create Azure resources, Dockerfiles, and Container Apps; set Azure and database environment variables. |
| External configuration repository/service | Not detected | — | No Spring Cloud Config, Azure App Configuration, AWS AppConfig, Consul, or external configuration repository reference found. |
| Secret store | Not detected | — | No Key Vault, HashiCorp Vault, AWS Secrets Manager, or encrypted-property integration found. |
| Container/orchestrator manifests | Not present | — | No checked-in Dockerfile, Compose file, Kubernetes manifest, ConfigMap, or Secret manifest. Deployment scripts generate Dockerfiles. |

## Build Profiles

No Maven `<profiles>` or profile-specific dependency resolution were found. Both modules inherit Spring Boot's managed dependency versions and use the Spring Boot Maven plugin.

| Profile | Activation | Purpose | Key Dependencies/Plugins |
|---|---|---|---|
| None (no named Maven profiles) | No profile activation | Builds use the standard Maven lifecycle for the parent and both modules. | Spring Boot Maven plugin in each module; dependency versions managed by Spring Boot. |

## Runtime Profiles

| Profile | Activation Method | Config Files | Key Overrides |
|---|---|---|---|
| `dev` | Explicitly passed by `scripts/startapp.sh` and `scripts/startapp.cmd` as `-Dspring-boot.run.profiles=dev`; not set as a global default. | Module `application.properties` files | Selects local file storage/processing implementations. `local.storage.directory` defaults in code to `../storage`. |
| `!dev` (non-`dev`) | Implicit when `dev` is not active. | Module `application.properties` files | Selects S3 storage/processing implementations. |
| `backup` | Must be explicitly activated; no activation in the checked-in launch scripts. | Web module `application.properties` | Enables the web module's backup message processor. |
| Azure deployment | No Spring profile is explicitly set by the deployment scripts. | Module `application.properties` plus Container App environment variables | The default non-`dev` profile applies. The scripts provide Azure variables and PostgreSQL connection variables; the current application properties and dependencies still configure AWS S3 and RabbitMQ. |

Profile-specific `application-{profile}.properties` files and `spring.profiles.active` defaults were not found. The local scripts activate only `dev`; no profile composition is configured there.

## Properties Inventory

### `web` module

| Property Key | Default | Profiles | Source |
|---|---|---|---|
| `spring.application.name` | `assets-manager` | All | `web/src/main/resources/application.properties` |
| `aws.accessKey` | Placeholder (`your-access-key`) | All; used by S3 configuration outside `dev` | `web/src/main/resources/application.properties`; expected credential input |
| `aws.secretKey` | `[MASKED]` (placeholder in source) | All; sensitive | `web/src/main/resources/application.properties`; no external secret resolver |
| `aws.region` | `us-east-1` | All; used by S3 configuration outside `dev` | `web/src/main/resources/application.properties` |
| `aws.s3.bucket` | Placeholder (`your-bucket-name`) | All; used by S3 service outside `dev` | `web/src/main/resources/application.properties` |
| `spring.servlet.multipart.max-file-size` | `10MB` | All | `web/src/main/resources/application.properties` |
| `spring.servlet.multipart.max-request-size` | `10MB` | All | `web/src/main/resources/application.properties` |
| `spring.rabbitmq.host` | `localhost` | All | `web/src/main/resources/application.properties`; can be overridden by standard Spring environment-variable binding |
| `spring.rabbitmq.port` | `5672` | All | `web/src/main/resources/application.properties`; can be overridden by standard Spring environment-variable binding |
| `spring.rabbitmq.username` | `guest` | All | `web/src/main/resources/application.properties`; can be overridden by standard Spring environment-variable binding |
| `spring.rabbitmq.password` | `[MASKED]` | All; sensitive | `web/src/main/resources/application.properties`; no external secret resolver |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/assets_manager` | All | `web/src/main/resources/application.properties`; Azure deployment script maps the Spring property to `SPRING_DATASOURCE_URL` |
| `spring.datasource.username` | `postgres` | All | `web/src/main/resources/application.properties`; Azure deployment script maps the Spring property to `SPRING_DATASOURCE_USERNAME` |
| `spring.datasource.password` | `[MASKED]` | All; sensitive | `web/src/main/resources/application.properties`; no external secret resolver |
| `spring.jpa.hibernate.ddl-auto` | `update` | All | `web/src/main/resources/application.properties` |
| `spring.jpa.properties.hibernate.dialect` | `org.hibernate.dialect.PostgreSQLDialect` | All | `web/src/main/resources/application.properties` |
| `spring.jpa.show-sql` | `true` | All | `web/src/main/resources/application.properties` |
| `local.storage.directory` | `../storage` (code-level default) | `dev` | `@Value` default in `web/.../LocalFileStorageService.java`; no property entry in the properties file |

### `worker` module

| Property Key | Default | Profiles | Source |
|---|---|---|---|
| `spring.application.name` | `assets-manager-worker` | All | `worker/src/main/resources/application.properties` |
| `aws.accessKeyId` | Placeholder (`your-access-key-Id`) | All; used by S3 configuration | `worker/src/main/resources/application.properties`; expected credential input |
| `aws.secretKey` | `[MASKED]` (placeholder in source) | All; sensitive | `worker/src/main/resources/application.properties`; no external secret resolver |
| `aws.region` | `us-east-1` | All; used by S3 configuration | `worker/src/main/resources/application.properties` |
| `aws.s3.bucket` | Placeholder (`your-bucket-name`) | All; used by S3 processing outside `dev` | `worker/src/main/resources/application.properties` |
| `spring.rabbitmq.host` | `localhost` | All | `worker/src/main/resources/application.properties`; can be overridden by standard Spring environment-variable binding |
| `spring.rabbitmq.port` | `5672` | All | `worker/src/main/resources/application.properties`; can be overridden by standard Spring environment-variable binding |
| `spring.rabbitmq.username` | `guest` | All | `worker/src/main/resources/application.properties`; can be overridden by standard Spring environment-variable binding |
| `spring.rabbitmq.password` | `[MASKED]` | All; sensitive | `worker/src/main/resources/application.properties`; no external secret resolver |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/assets_manager` | All | `worker/src/main/resources/application.properties`; Azure deployment script supplies the corresponding `SPRING_DATASOURCE_URL` |
| `spring.datasource.username` | `postgres` | All | `worker/src/main/resources/application.properties`; Azure deployment script supplies the corresponding `SPRING_DATASOURCE_USERNAME` |
| `spring.datasource.password` | `[MASKED]` | All; sensitive | `worker/src/main/resources/application.properties`; no external secret resolver |
| `spring.jpa.hibernate.ddl-auto` | `update` | All | `worker/src/main/resources/application.properties` |
| `spring.jpa.properties.hibernate.dialect` | `org.hibernate.dialect.PostgreSQLDialect` | All | `worker/src/main/resources/application.properties` |
| `local.storage.directory` | `../storage` (code-level default) | `dev` | `@Value` default in `worker/.../LocalFileProcessingService.java`; no property entry in the properties file |

Spring's standard environment-variable binding can override Spring properties, including `SPRING_RABBITMQ_*` and `SPRING_DATASOURCE_*`. The Azure scripts explicitly set the datasource URL and username for both apps; no explicit property placeholders such as `${ENV_VAR}` occur in the application property files. The web module uses `aws.accessKey`, while the worker uses `aws.accessKeyId`.

## Startup Parameters & Resource Requirements

| Service | JVM/Runtime Options | Memory | Instance Count |
|---|---|---|---|
| Web module (local) | `spring-boot:run`; `-Dspring.pid.file=.../pids/web.pid`; `-Dspring-boot.run.profiles=dev`; no heap options specified | Not specified | One process launched by the local script |
| Worker module (local) | `spring-boot:run`; `-Dspring.pid.file=.../pids/worker.pid`; `-Dspring-boot.run.profiles=dev`; no heap options specified | Not specified | One process launched by the local script |
| Web Container App | Generated image uses `eclipse-temurin:21-jre-alpine`; entrypoint `java -jar app.jar`; port `8080`; no heap options or CPU/memory limits specified | Not specified | Minimum 1, maximum 3 replicas |
| Worker Container App | Generated image uses `eclipse-temurin:21-jre-alpine`; entrypoint `java -jar app.jar`; no heap options or CPU/memory limits specified | Not specified | Minimum 1, maximum 3 replicas |

## Startup Dependency Chain

1. Local scripts start PostgreSQL (`postgres:latest`) and RabbitMQ (`rabbitmq:management`) containers, then wait a fixed 10 seconds. No container health checks or readiness polling are configured.
2. After the fixed delay, the web module and worker module are launched concurrently. Both use the local PostgreSQL and RabbitMQ endpoints configured in their `application.properties`.
3. In the Azure scripts, PostgreSQL Flexible Server, Service Bus, and Storage are provisioned before the Container Apps. PostgreSQL connection configuration is created for the web app and its URL/username are passed to both apps.
4. The Azure scripts do not configure application readiness probes or startup wait/retry settings. They create Service Bus and Azure Storage resources, but the current module properties and dependencies still reference RabbitMQ and AWS S3; those Azure resources are not wired to the current application configuration.

## Secrets & Sensitive Configuration

| Secret Reference | Type | Storage (masked) |
|---|---|---|
| `web`: `aws.secretKey` | AWS credential | `application.properties` placeholder; `[MASKED]`; no secret-store reference |
| `worker`: `aws.secretKey` | AWS credential | `application.properties` placeholder; `[MASKED]`; no secret-store reference |
| `web`: `spring.rabbitmq.password` | RabbitMQ credential | `application.properties`; `[MASKED]` |
| `worker`: `spring.rabbitmq.password` | RabbitMQ credential | `application.properties`; `[MASKED]` |
| `web`: `spring.datasource.password` | PostgreSQL credential | `application.properties`; `[MASKED]` |
| `worker`: `spring.datasource.password` | PostgreSQL credential | `application.properties`; `[MASKED]` |
| Local PostgreSQL container password | PostgreSQL credential | Hard-coded in local startup scripts; value omitted |
| Azure Storage account key | Provisioning credential | Retrieved by deployment script for container creation; not configured as an application secret |

### Secrets Provisioning Workflow

No Key Vault, Vault, AWS Secrets Manager, encrypted-property mechanism, or deployment secret-binding workflow is configured for the current application's AWS and RabbitMQ credentials. The properties files contain credential placeholders or masked values and must be supplied through a secure external mechanism before those integrations can authenticate. The local startup scripts use a fixed demo PostgreSQL credential and do not provide a production secret mechanism.

The Azure deployment scripts create one user-assigned managed identity and assign Storage Blob Data Contributor, Azure Service Bus Data Owner, and AcrPull roles. They set `AZURE_CLIENT_ID`, Azure Storage identifiers, and the Service Bus namespace on both Container Apps, and use an Azure Service Connector to retrieve datasource URL and username values for both apps. The scripts do not configure Key Vault access or supply an AWS S3 credential or RabbitMQ connection. The current modules still declare AWS S3 and RabbitMQ configuration; Azure identity and service variables alone do not replace those property sources.

## Feature Flags

| Flag Name | Default | Controlled By |
|---|---|---|
| `dev` profile | Inactive unless explicitly activated; local startup scripts activate it | `-Dspring-boot.run.profiles=dev`; selects local storage implementations |
| Non-`dev` storage profile | Active when `dev` is not active | Spring `@Profile("!dev")`; selects S3 implementations |
| `backup` profile | Inactive unless explicitly activated | Spring `@Profile("backup")` on the web backup message processor |

No dedicated feature-flag framework, remote flag service, A/B configuration, or `@ConditionalOnProperty` toggle was found.

## Framework & Runtime Versions

| Component | Version | Source |
|---|---|---|
| Spring Boot | `2.7.18` | Parent version in root `pom.xml` |
| Java compilation target | `8` | `<java.version>` in root `pom.xml` |
| Java runtime in generated Azure images | Eclipse Temurin `21-jre-alpine` | Dockerfile content emitted by deployment scripts |
| AWS SDK for Java v2 (S3) | `2.25.13` | `aws-sdk.version` in each module POM |
| Spring AMQP, Spring Data JPA, PostgreSQL JDBC driver, Hibernate, Jackson | Managed by Spring Boot dependency management; individual versions not pinned in module POMs | Module POMs and Spring Boot parent |
| Maven Wrapper | `3.3.2` | `.mvn/wrapper/maven-wrapper.properties` |
| Maven distribution | `3.9.9` | `.mvn/wrapper/maven-wrapper.properties` |
| PostgreSQL container (local) | `latest` tag | `scripts/startapp.sh`, `scripts/startapp.cmd` |
| RabbitMQ container (local) | `management` tag; no fixed version | `scripts/startapp.sh`, `scripts/startapp.cmd` |

> Note: The Azure scripts generate Java 21 container images while the Maven build declares Java 8 as its compilation target. The deployment scripts also provision Azure Service Bus and Storage, whereas the current modules' configuration declares RabbitMQ and AWS S3.
