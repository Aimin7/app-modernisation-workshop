# Targets

## Target Frameworks

| Language / Framework | Target Version | Notes |
|----------------------|----------------|-------|
| Java | JDK 25 | Java 8에서 정식 JDK 25로 업그레이드한다. EA 버전은 사용하지 않는다. |
| Spring Boot | 4.1.2 | JDK 25 및 라이브러리와의 호환성, 지원 조건을 확인한다. 다른 안정 버전은 근거를 제시하고 변경 승인을 받은 경우에 사용한다. |

## Target Compute Services

| Platform | Use When |
|----------|----------|
| Azure Container Apps (Linux) | 최종 애플리케이션 환경 |

## Target Data Services

| Service | Use When |
|---------|----------|
| Azure Database for PostgreSQL Flexible Server | PostgreSQL 이전 대상 |
| Private Blob Storage | 로컬 파일 및 S3 이전 대상 |

## Target Integration Services

| Service | Use When |
|---------|----------|
| Azure Service Bus | RabbitMQ 이전 대상 |
