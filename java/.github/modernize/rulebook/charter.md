# Charter

## Scope

### Covered Applications and Languages

이 기준은 현재 승인된 현대화 계획에 포함된 Java 애플리케이션에 적용한다. 대상 애플리케이션에는 web과 worker가 포함된다.

## Modernization Strategy (6R Guidelines)

Java 애플리케이션은 Linux Azure Container Apps로 Replatform한다.

## Principles

- web과 worker, 기존 화면, 업로드, 파일 조회, 비동기 썸네일 동작을 유지한다. 불필요한 프런트엔드 재작성은 하지 않는다.
- dev 프로필의 업로드는 DB에 메타데이터를 기록하지 않는다. dev 프로필을 사용하지 않는 S3 처리 경로의 DB 기록과 조회는 별도 이전 대상이며, 로컬에서 확인한 원본 기능과 구분한다.
