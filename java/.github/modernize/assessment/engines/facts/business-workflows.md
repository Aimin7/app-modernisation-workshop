# Core Business Workflows

이 애플리케이션은 사용자가 이미지 파일을 저장하고 조회하며, 비동기 작업으로 썸네일을 생성하도록 지원합니다. 개발 프로필에서는 로컬 파일 시스템을, 그 외 프로필에서는 Amazon S3를 사용합니다.

## Domain Entities

| Entity | Service / Bounded Context | Description | Key Relationships |
|---|---|---|---|
| Stored Image | Web / Asset Storage | 사용자가 업로드하고 조회 또는 삭제하는 원본 이미지입니다. | 이미지마다 선택된 저장소에 원본 파일이 있으며, 처리 완료 후 썸네일이 추가될 수 있습니다. |
| Image Metadata | Web and Worker / Asset Catalog | S3에 저장된 이미지와 업로드·썸네일 정보를 연결하는 카탈로그 항목입니다. | S3 객체 키를 원본 및 썸네일 객체와 연결합니다. 로컬 저장 프로필에서는 사용하지 않습니다. |
| Image Processing Request | Web to Worker / Image Processing | 원본 객체의 키, 저장소 유형 등 썸네일 작업에 필요한 정보를 전달하는 메시지입니다. | 저장된 원본 이미지를 참조하고 해당 저장소 유형의 작업자가 처리합니다. |
| Thumbnail | Worker / Image Processing | 원본 이미지를 축소·보정한 파생 이미지입니다. | 원본 이미지의 키를 바탕으로 생성되며, S3에서는 해당 이미지의 메타데이터에도 키와 URL이 기록됩니다. |

## Service-to-Domain Mapping

| Service | Domain Context | Owned Entities | External Dependencies |
|---|---|---|---|
| `web` | Asset Storage, Asset Catalog | Stored Image, Image Metadata, Image Processing Request | 로컬 파일 시스템 또는 S3, RabbitMQ, PostgreSQL |
| `worker` | Image Processing | Thumbnail, Image Metadata 갱신 | 로컬 파일 시스템 또는 S3, RabbitMQ, PostgreSQL |

`web`과 `worker`는 별도 Maven 모듈이며, 하나의 `image-processing` RabbitMQ 큐로 비동기 통신합니다. 원본 파일은 선택된 파일 저장소의 원본이며, S3 모드의 메타데이터는 양 모듈이 같은 PostgreSQL 저장소에서 읽고 씁니다. 로컬 모드에서는 이미지와 썸네일이 로컬 파일 시스템에 저장되고 메타데이터 카탈로그는 갱신되지 않습니다. 각 저장소 유형의 작업자가 해당 유형의 메시지만 처리하고, 다른 유형의 메시지는 성공적으로 처리된 것으로 확인합니다.

## Primary Workflows

### Workflow 1: 이미지 업로드 및 썸네일 생성

1. 사용자가 `POST /storage/upload`로 파일을 제출합니다. 컨트롤러는 빈 파일을 거부하고 `StorageService`에 저장을 요청합니다.
2. 활성 프로필에 따라 서비스가 파일을 저장합니다. 개발 프로필에서는 원래 파일 이름을 사용하고 상대 경로 구성 요소를 거부합니다. 그 외 프로필에서는 UUID 접두사가 붙은 S3 객체 키를 생성합니다.
3. 저장 후 서비스는 키, 콘텐츠 유형, 저장소 유형, 크기를 담은 처리 요청을 `image-processing` 큐에 게시합니다. S3 모드에서는 이어서 이미지 메타데이터도 저장합니다.
4. 작업자는 메시지의 저장소 유형이 자신이 담당하는 유형과 일치하는지 확인합니다. 일치하면 원본을 가져와 최대 변 길이 600픽셀을 기준으로 축소하고 보정한 뒤 썸네일을 저장합니다.
5. S3 모드에서는 작업자가 기존 이미지 메타데이터에 썸네일 키와 URL을 반영합니다. 로컬 모드에서는 파일 시스템에 썸네일을 저장합니다.
6. 처리가 성공하면 메시지를 확인(ack)합니다. 예외가 발생하면 거부(nack)하며 재큐잉하지 않습니다. 주석에는 dead-letter exchange를 통한 지연 재시도가 언급되어 있지만, 코드의 큐 정의만으로는 해당 라우팅이 설정되는지 확인할 수 없습니다.

### Workflow 2: 이미지 탐색, 조회 및 삭제

사용자가 `GET /storage`로 저장 항목을 탐색하면 활성 저장 서비스가 파일 시스템 또는 S3의 항목을 반환합니다. S3 모드에서는 업로드 시각을 메타데이터에서 가져오고, 메타데이터가 없으면 S3의 최종 수정 시각을 사용합니다. 사용자는 목록에서 항목을 열거나 다운로드할 수 있으며, 삭제를 요청하면 서비스는 원본과 썸네일을 제거하고 S3 모드에서는 연결된 메타데이터도 삭제합니다. 삭제 성공 또는 실패에 따라 화면에 결과 메시지를 표시합니다.

## Cross-Service Data Flows

이미지 처리 흐름은 `web` 모듈이 원본을 저장하고 RabbitMQ 메시지를 발행한 뒤 `worker` 모듈이 이를 소비하는 비동기 방식입니다. 메시지에는 파일 본문이 아니라 원본 키, 콘텐츠 유형, 저장소 유형, 크기가 포함되므로 작업자는 같은 저장소에서 원본을 읽어야 합니다. 작업자는 메시지 유형이 자신과 다르면 처리하지 않고 확인하므로 로컬 및 S3 모드의 작업자가 같은 큐를 공유할 수 있습니다.

S3에서는 업로드 서비스가 PostgreSQL에 기본 메타데이터를 기록하고 작업자가 썸네일 생성 후 같은 항목을 갱신합니다. 파일 저장, 큐 발행, 메타데이터 저장은 하나의 원자적 트랜잭션으로 묶여 있지 않아 단계 중 실패하면 객체, 메시지, 메타데이터 사이에 일시적 또는 지속적인 불일치가 생길 수 있습니다. 로컬 모드에서는 파일 시스템이 원본과 썸네일의 기준 저장소이며 DB 메타데이터 흐름은 없습니다. 서비스 간 호출의 회로 차단기나 대체 응답 경로는 확인되지 않았습니다.

## Business Workflow Sequence

```mermaid
sequenceDiagram
    participant User as "User"
    participant Web as "Web application"
    participant Storage as "Selected storage"
    participant Queue as "Image processing queue"
    participant Worker as "Worker"
    participant Catalog as "Image metadata"

    User->>Web: Submit an image
    Web->>Web: Reject an empty upload
    alt Development profile
        Web->>Storage: Save file using cleaned filename
    else Other profiles
        Web->>Storage: Save file under generated S3 key
    end
    Storage-->>Web: Stored object key
    Web->>Queue: Publish key, content type, storage type, and size
    opt S3 storage
        Web->>Catalog: Save image metadata
    end
    Web-->>User: Report upload success
    Queue->>Worker: Deliver processing request
    alt Worker storage type matches request
        Worker->>Storage: Download original image
        Worker->>Worker: Resize and sharpen thumbnail
        Worker->>Storage: Save thumbnail
        opt S3 storage
            Worker->>Catalog: Update thumbnail key and URL
        end
        Worker-->>Queue: Acknowledge successful processing
    else Worker storage type does not match
        Worker-->>Queue: Acknowledge without processing
    end
    Note over Worker,Queue: On processing error the worker rejects without requeue; dead-letter routing is not confirmed by the queue definition.
```

## Business Rules & Decision Logic

- **Upload validation:** The web controller rejects empty uploads. In local storage, the service cleans the submitted filename and rejects names containing `..`. The servlet multipart configuration limits a file to 10 MB and a request to 10 MB.
- **Storage selection:** The `dev` profile selects local storage and local file processing; other profiles select S3 storage and S3 file processing.
- **Object identity:** S3 object keys receive a UUID prefix; local objects use the cleaned submitted filename. The thumbnail key is derived by inserting `_thumbnail` before the file extension.
- **Thumbnail processing:** Only a worker whose storage type matches the message processes it. The generated thumbnail preserves aspect ratio with a maximum dimension of 600 pixels, uses progressive scaling, and applies sharpening.
- **Metadata lifecycle:** S3 uploads create metadata; thumbnail completion adds thumbnail details; deletion removes the metadata entry. Local storage does not persist this catalog information.
- **Deletion behavior:** The storage service deletes the original and attempts to delete its derived thumbnail. The web controller reports operation success or failure to the user.
- **State and consistency:** There is no explicit business state machine or transaction spanning storage, RabbitMQ, and PostgreSQL. Thumbnail availability is asynchronous and may lag behind a successful upload.
- **Message handling:** Successful processing and storage-type mismatches are acknowledged. Processing errors are rejected without requeue; the actual dead-letter or retry behavior depends on broker configuration not shown in the project code.
- **Authorization and audit:** No business-level authorization or durable audit trail was identified in the inspected workflow code.
