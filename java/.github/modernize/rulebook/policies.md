# Policies

## Security Requirements

### Authentication & Authorization

- 관리 ID와 최소 권한을 사용한다.
- DB 내부 보안 주체(principal) 및 권한은 ARM 역할과 구분한다.
- 이전 작업을 수행할 계정을 별도로 정한다.

### Secrets Management

- 비밀정보를 코드, 설정 또는 Git에 저장하지 않는다.

### Network Security

- TLS를 사용한다.

## Guardrails (Hard Boundaries)

### Prohibited Technologies

- AKS와 App Service를 사용하지 않는다.

### Prohibited Patterns

- Blob을 공개하거나 무기한 SAS URL로 우회하지 않는다.
- 원격 빌드, ACR Tasks, `az acr build`를 사용하지 않는다.
- 현대화 계획 실행에 Azure 리소스 생성, DB 변경 및 데이터 이전, 이미지 게시, 배포 또는 삭제를 포함하지 않는다. 참가자는 별도 승인 후 직접 실행한다.
- 설치, 외부 서비스 사용, S3 데이터 이전 및 AWS 접근은 별도로 승인받는다.

### Required Elements

- 메시지 중복 수신, 재시도, dead-letter 및 종료 시 처리 동작을 유지한다.
- 현대화 계획 하나에 기준 테스트, 업그레이드, Azure 코드, azd 산출물을 이 순서로 포함한다.
- azd, Bicep 및 로컬 컨테이너 엔진을 사용한다.

## Validation & Quality Gates

### Required Scanners/Tools

- Windows에서는 PowerShell 7에서 `. ../scripts/use-java.ps1 -Jdk 8` 또는 `-Jdk 25`를 사용해 JDK를 선택한다.
- macOS/Linux에서는 `source ../scripts/use-java.sh --jdk 8` 또는 `--jdk 25`로 JDK를 선택한다.
- JDK 선택과 같은 셸에서 Maven Wrapper를 사용한다.

### Pipeline Gates

- 계획에는 변경 파일, 버전 선택 근거, 검증 명령, 중단 기준 및 복구 기준을 명시한다.
- 버전, 종료 코드 및 실제 테스트 수를 기록한다.
- 테스트를 삭제하거나 건너뛰고 성공한 것으로 처리하지 않는다.
- 실제 실행 결과와 실행하지 않은 통합 테스트를 구분한다.
