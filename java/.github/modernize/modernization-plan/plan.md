# Java 앱 현대화 계획

## 상태와 범위

이 계획은 평가 보고서 `../assessment/reports-20261127103135/`와 `../rulebook/`을 바탕으로 수동 작성했다. 사용자는 계획 범위와 CLI 대신 직접 구현·검증을 승인했다. 작업 목록은 `tasks.json`에 있으며, 수동 작성 목록과 Modernize CLI Execute의 호환성은 확인되지 않았다. CLI로 실행하려면 형식 검증과 별도 실행 승인이 필요하다.

대상은 Java 8 및 Spring Boot 2.7.18 기반 web/worker 앱이다. Linux Azure Container Apps를 목표로 화면, 업로드, 목록·조회·삭제, 비동기 썸네일과 기존 메시지 계약을 보존한다. dev 업로드는 DB 메타데이터를 기록하지 않고, 비-dev S3 경로의 메타데이터 기록·조회는 별도로 검증한다.

평가는 필수 차단 항목 6개와 잠재 이슈 7개를 보고했다. 로컬 파일 시스템과 JDBC, Dockerfile 부재, 지원 종료된 Spring Boot/Framework 및 제거된 Java 어노테이션이 주요 이슈다. 보안 결과는 자동 생성된 후보로, 경로 검증·동시성·리소스 해제·이미지 크기 등을 재현해 확인한다. CVE 0건이라는 보고는 모든 의존성이 안전하다는 보증이 아니다.

## 공통 제약과 게이트

- 정식 JDK 25와 Spring Boot 4.1.2를 기준으로 JDK, Spring Framework/Jakarta, Maven 플러그인과 라이브러리의 호환성·지원 근거를 확인한다. 확인되지 않으면 중단하며 다른 버전은 별도 승인을 받는다. EA, 유료 지원 및 비공개 저장소를 전제하지 않는다.
- macOS/Linux는 같은 셸에서 `source ../scripts/use-java.sh --jdk 8` 또는 `--jdk 25`, Windows PowerShell 7은 `. ../scripts/use-java.ps1 -Jdk 8` 또는 `-Jdk 25`를 실행한다. `./mvnw -version`과 `./mvnw clean verify`를 사용하고 Windows는 `./mvnw.cmd`를 사용한다.
- 각 단계에서 버전, 종료 코드, 실제 테스트 수와 실패·미실행 테스트를 기록한다. 실패하면 다음 단계로 넘어가지 않는다. 테스트 삭제나 건너뛰기를 성공으로 취급하지 않는다.
- 마지막 성공 단계와 변경 파일을 기록한다. 실패 시 로그를 보존하고 그 단계의 변경만 검토·수정 또는 안전하게 복구한 뒤 해당 게이트부터 재실행한다. 다른 사람의 작업을 되돌리지 않는다.
- 도구 설치, 외부 서비스 사용과 비용 발생 작업은 별도 승인한다. 실제 Azure 리소스 생성·변경·삭제, DB 변경과 데이터 이전, AWS/S3 접근, 이미지 게시 및 배포는 실행 작업에서 제외한다.
- 관리 ID, TLS, 최소 권한을 사용하며 비밀정보를 소스나 Git에 저장하지 않는다. 공개 Blob, 무기한 SAS, 원격 빌드, ACR Tasks 및 `az acr build`를 사용하지 않는다.

## 실행 기록과 결정

- Java 8 기준선: Zulu 8.0.512.0+9, `./mvnw clean verify` 성공.
- JDK 25 회귀: Temurin 25.0.5.1+2, Maven 3.9.9, `./mvnw clean verify` 종료 코드 0. web 4개, worker 7개 테스트 실행; 실패·오류·스킵 0개.
- 같은 JDK에서 `./mvnw -pl web,worker -am verify`도 종료 코드 0. 현재 테스트는 기존 RabbitMQ와 로컬/S3 구현을 대상으로 하며 Azure 구현은 아직 검증하지 않았다.
- [Spring Boot 4.1.2 공식 요구사항](https://github.com/spring-projects/spring-boot/blob/v4.1.2/documentation/spring-boot-docs/src/docs/antora/modules/ROOT/pages/system-requirements.adoc)은 Java 17~27과 Maven 3.6.3 이상을 지원한다. [Spring Cloud Azure 릴리스 기록](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/spring/CHANGELOG.md)은 7.5.0과 Spring Boot 4.1.2의 호환성을 명시한다. 스냅샷의 7.4.0은 4.1.2에서 테스트되지 않았으므로 그대로 사용하지 않는다.
- 사용자는 실패 메시지를 Service Bus에서 즉시 재전달하고 총 10회 전달 후 dead-letter 큐에 보관하도록 승인했다. 기존 RabbitMQ 큐에는 dead-letter 설정이 없어 worker의 `basicNack(..., false, false)`는 실패 메시지를 폐기한다. 이는 의도적인 동작 변경이다.
- 사용자는 썸네일 처리 시 이미지 전체를 읽기 전에 4,000만 픽셀 초과 이미지를 거부하는 제한을 승인했다. 제한 초과 이미지는 처리 실패로 재전달 후 dead-letter 처리된다.
- 사용자는 dev 업로드에서도 파일명 덮어쓰기 대신 업로드마다 고유 키를 생성하도록 승인했다. dev 프로필은 계속 메타데이터를 기록하지 않는다.
- Azure 코드와 모의 검증 후 JDK 25에서 `./mvnw clean verify` 및 `./mvnw -pl web,worker -am verify`가 종료 코드 0으로 성공했다. 각 실행에서 web 15개, worker 21개 테스트가 실행됐고 실패·오류·스킵은 0개다. 모의 테스트는 실제 서비스 검증이 아니다.

### 보안 평가 후보 검토

평가의 12개 후보는 기존 코드에 대한 자동 분석이며 아래 결과는 현재 코드에 한정한다.

| 후보 | 검토 결과 |
| --- | --- |
| CWE-662, CWE-820 | 기존 로컬 파일 서비스는 운영 소스에서 제거됐다. Blob 고유 키와 조건부 메타데이터 업데이트로 일부 경합을 줄였으나 실제 분산 경합은 미검증이다. |
| CWE-259, CWE-798 | 운영 datasource는 하드코딩된 자격 증명 대신 passwordless 인증을 사용한다. 이전 로컬 시작 스크립트는 남아 있으나 현재 Azure 앱 실행 절차가 아니다. |
| CWE-778 | 파일 조회를 포함한 storage 요청이 로깅 인터셉터를 거치도록 변경했다. 사용자 식별과 감사 로그의 완전성은 검증되지 않았다. |
| CWE-22, CWE-36, CWE-99 | 운영 코드의 클라이언트 파일명을 Blob 키로 검증하고 경로 구분자 등을 거부한다. 취약 후보인 로컬 파일 구현은 테스트 소스에만 남았다. |
| CWE-477 | 운영 MVC 설정은 현재 인터페이스 `WebMvcConfigurer`, `HandlerInterceptor`를 사용한다. |
| CWE-772, CWE-775 | 평가 대상인 `Files.walk`를 사용하는 로컬 구현은 테스트 소스에만 남았다. |
| CWE-789 | 이미지 디코딩 전에 크기를 검사하고 4,000만 픽셀 초과를 거부한다. |

미해결 위험: 업로드의 Blob 저장·DB 저장·메시지 전송은 원자적이지 않다. `backup` 프로필은 worker와 같은 큐의 메시지를 소비·완료하므로 썸네일 처리를 방해할 수 있다. 실제 dead-letter 전환, Azure 인증과 토큰 갱신, Blob 동시성은 검증하지 않았다.

배포 준비 도구가 요구하는 별도 `.azure/deployment-plan.md` 작성, Azure 읽기 전용 조회, 로컬 quota 및 resource-graph 확장 설치와 `Microsoft.Quota` 공급자 등록은 사용자 승인을 받아 수행했다. 조회 대상 리전의 Container Apps 환경과 스토리지 계정 쿼터는 각각 사용 0 / 한도 1, 사용 0 / 한도 250이다. PostgreSQL Flexible Server의 서비스별 API는 전체 vCPU 사용 0 / 한도 384, 버스터블 계열 사용 0 / 한도 40을 반환했고 리전 SKU 목록에는 Standard_B1ms가 있다. 이는 실제 프로비저닝 시 용량을 보장하지 않는다. 다른 서비스 쿼터, 네트워크 경로, 비용과 배포 계획 승인은 미완료이므로 배포 산출물 생성은 보류한다.

Container Apps의 소비 코어 쿼터는 생성된 환경별로만 조회할 수 있다. 현재 환경은 없으며 비용이 발생할 수 있는 생성은 승인되지 않았다. [공식 쿼터 안내](https://learn.microsoft.com/en-us/azure/container-apps/quotas)에 따라 해당 한도는 미확인으로 남긴다.

### 실습 04 검토 및 통합 테스트 준비

- PostgreSQL의 passwordless, 관리 ID 선택과 TLS `verify-full` 설정은 `web/src/main/resources/application.properties:5-15` 및 worker의 동일 설정에 있다. 실제 커넥션 풀의 토큰 갱신과 Azure 연결은 미검증이다. 로컬 CLI 자격 증명은 `AZURE_MANAGED_IDENTITY_ENABLED=false`일 때의 SDK 기본 체인이며 CLI만으로 제한되지 않는다.
- web은 `BlobStorageService.java:67-92`에서 Blob 업로드, 비-dev DB 저장과 메시지 전송을 수행하고 `:46-50`, `:95-115`에서 목록·조회·삭제를 수행한다. dev는 DB 쓰기를 생략한다. 세 작업은 원자적이지 않으므로 실패 후 잔여 데이터가 가능하다. Blob 키 검증은 `BlobKeyValidator.java`에 있다.
- worker는 `AbstractFileProcessingService.java:27-78`에서 메시지를 처리하고 성공 시 complete, 실패 시 abandon한다. `BlobFileProcessingService.java:28-50`은 원본과 썸네일을 처리한다. 중복·삭제 경합은 모의 테스트만 통과했고 모든 분산 경합과 dead-letter는 실제로 확인하지 않았다.
- `web/src/main/java/com/microsoft/migration/assets/service/BackupMessageProcessor.java:21-41`의 backup 리스너는 worker와 같은 큐에서 메시지를 완료할 수 있다. 모두 썸네일 처리해야 하는 경우 함께 사용하지 않는다. 큐와 역할 설정을 검증할 Bicep이 없어 최소 권한과 큐의 `maxDeliveryCount=10`은 미확인이다.
- `worker/pom.xml:107-129`의 `azure-it` 프로필은 기본 테스트와 분리된 세 통합 테스트를 선택한다. `worker/src/test/java/com/microsoft/migration/assets/worker/azureit/`에 DB, Blob 및 세션 전용 Service Bus 테스트와 대상 검증을 준비했다. `scripts/run-azure-it.sh` 및 `.ps1`은 대상과 데이터 범위를 표시하고 대화형 승인 후에만 실행한다. 기존 DB 행과 Blob은 자동 삭제하지 않는다.
- JDK 25와 Maven 오프라인 `clean verify`에서 web 15개, worker 24개 테스트가 통과했으며 실패·오류·스킵은 없다. Bash 3.2 가짜 명령 테스트에서 성공, 조회 실패, 구독 불일치, 큐 충돌, 사용자 거부, 비대화형, Maven 실패, 보고서 누락과 스킵 사례를 확인했다. 실제 Azure 연결 테스트는 실행하지 않았다.
- 이 시스템에는 Bash 5와 PowerShell이 없어 해당 셸 및 PowerShell 가짜 명령 검증은 수행하지 못했다. 사용자는 두 도구의 추가 설치를 허용하지 않았다. `azure.yaml`과 실제 테스트 리소스도 아직 없어 04의 전체 완료 조건은 충족하지 않았다. Azure 리소스 생성 없이 가능한 범위까지만 준비했다.

## 순서와 검증

1. **Java 8 기준선** — `web/src/test/`, `worker/src/test/`와 필요한 테스트 데이터만 보강한다. 업로드·조회·삭제, 썸네일, 메시지 처리 및 두 프로필의 메타데이터 차이를 고정한다. 현재 확인된 `clean verify`는 worker 테스트 4개 성공이며 web 테스트는 보강이 필요하다. 동일 셸의 Java 8 전체 빌드와 테스트를 통과해야 한다.
2. **JDK 및 프레임워크 업그레이드** — `pom.xml`, `web/pom.xml`, `worker/pom.xml`, 관련 Java 소스와 테스트를 대상으로 버전 근거를 기록하고 호환성 변경을 수행한다. 정식 JDK 25에서 전체 `clean verify`와 기준선 회귀 테스트가 통과해야 한다.
3. **Azure 서비스 코드** — web/worker의 설정, 서비스, 메시지 처리, 저장소 및 테스트를 변경한다. PostgreSQL은 Flexible Server, RabbitMQ는 Service Bus, 로컬 파일과 S3는 비공개 Blob으로 옮긴다. 중복 메시지, 확인·재시도·dead-letter·종료 처리, 이미지 키 검증 및 프로필별 메타데이터 동작을 모의 단위 테스트로 검증한다. 기존 동작과 다른 목표 동작이 필요하면 차이를 기록하고 승인을 받는다.
4. **통합·보안 검토** — 모의 의존성으로 web/worker 경계를 검증하고 평가의 보안 후보를 재현해 필요한 범위만 조치한다. 실제 Azure 연동은 수행하지 않았음을 명시한다. 전체 빌드와 테스트가 실패하면 산출물 단계로 진행하지 않는다.
5. **배포 산출물 준비** — `web/Dockerfile`, `worker/Dockerfile`, 앱 루트 `azure.yaml`, `infra/`의 Bicep 및 별도 DB 초기화 SQL과 안내를 준비한다. 정적 검증과 승인된 로컬 엔진 빌드만 수행한다. DB 내부 principal과 권한은 ARM 역할과 구분하고 초기화 운영자를 워크로드 관리 ID와 별도로 식별한다. 실행할 SQL과 데이터 이전은 별도 승인 대상이다.

각 단계의 구체적인 의존성 및 완료 조건은 `tasks.json`을 따른다. 계획이나 범위를 바꾸면 두 파일을 함께 수정하고 재검토한다.

## 별도 참가자 절차 — 지금 실행하지 않음

사용자가 비용·대상 구독·권한과 Bicep을 검토한 뒤 별도 승인하면 `azd` 환경 선택 및 프로비저닝, DB 초기화, 로컬 이미지 빌드, 이미지 게시와 배포를 각각 수행한다. 기존 PostgreSQL과 S3 데이터 이전도 각각 별도 승인한다. 실제 연결·성능·장애 복구 검증은 모의 테스트와 별도로 계획한다.
