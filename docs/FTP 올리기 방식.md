# FTP 올리기 방식 (올리기는 FTP, 내려받기는 S3 주소)

> **한 줄 요약**: 앱이 파일을 API 서버로 보내면, 서버가 디스크에 끝까지 받은 뒤 업체 **FTP 업로드 서버**로 보내고 기록한다. 내려받기는 지금처럼 **S3 허가증 주소**로 저장소에서 바로 받는다.
>
> 왜: 업체 안내에 따르면 **FTP 프로토콜로 올린 파일만 트랜스코딩(동영상 변환)** 이 된다. S3 로 바로 넣으면 변환되지 않는다. (결정 D27)

## 1. 언제 쓰나

| 설정 (`app.storage`) | 올리기 | 내려받기 | 트랜스코딩 |
|---|---|---|---|
| `type: sftp` | 앱 → API → NAS(SFTP) | NAS → API → 앱 | 없음 |
| `type: s3`, `upload-via: direct` (기본) | 앱 → 저장소로 바로 | 저장소 → 앱 바로 | 안 됨 |
| **`type: s3`, `upload-via: ftp`** | **앱 → API → 업체 FTP** | **저장소 → 앱 바로** | **됨 (업체가 함)** |

- 사용자는 차이를 모른다. 같은 [올리기] 버튼이고, 앱이 서버에 물어서 길을 고른다.
- 모든 파일이 FTP 로 간다. 동영상만 골라 보내지 않는다.
- 지우기·옮기기는 S3 로 한다.
- SFTP 와 FTP 는 이름만 비슷한 **다른 프로토콜**이다. 그래서 NAS 용 SFTP 코드를 쓰지 못하고 따로 만들었다.

## 2. 전체 흐름

```mermaid
flowchart LR
    App["데스크톱 프로그램"]
    API["API 서버"]
    Disk[("서버 디스크<br/>임시 파일")]
    DB[("PostgreSQL<br/>목록 · 기록")]
    FTP["업체 FTP 업로드 서버<br/>(로컬: SFTPGo)"]
    S3[("오브젝트 스토리지<br/>(운영: Ceph · 로컬: SeaweedFS)")]

    App == "1. PUT /api/files (파일 내용)" ==> API
    API -- "2. 끝까지 받아 둠" --> Disk
    API == "3. FTP 로 보냄" ==> FTP
    FTP == "4. 저장 (+ 트랜스코딩)" ==> S3
    API -- "5. 목록 · 기록" --> DB
    S3 == "내려받기: 허가증 주소로 바로" ==> App
```

## 3. 올리기: 주고받는 순서

```mermaid
sequenceDiagram
    participant PC as 프로그램
    participant API as API 서버
    participant Disk as 서버 디스크
    participant FTP as 업체 FTP
    participant S3 as 저장소 (S3)
    participant DB as DB

    PC->>API: POST /api/uploads {폴더, 이름, 크기}
    API-->>PC: {direct: false} (서버로 보내세요)
    PC->>API: PUT /api/files (파일 내용)
    API->>DB: 같은 파일이 있나 (NEW / OVERWRITE)
    API->>Disk: 끝까지 받아 둠
    API->>API: 차례 기다림 (동시에 5개까지)
    API->>FTP: 접속, 로그인, 폴더 이동 (없으면 만듦)
    API->>S3: HEAD (보내기 전 상태 기억)
    API->>FTP: STOR 파일 이름 (바이너리)
    FTP-->>API: 226 다 받음
    API->>FTP: SIZE 파일 이름
    FTP-->>API: 크기
    API->>API: 보낸 크기와 같은지 확인
    API->>DB: 목록 고침 + 기록
    API->>Disk: 임시 파일 지움
    API-->>PC: 남긴 기록
```

프로그램에는 "준비 중 → 보내는 중 n% → 마무리 중"으로 보인다. "마무리 중"은 서버가 FTP 로 보내는 시간이다.

### FTP 가 실패로 끝났을 때: 정말 안 들어갔나

FTP 의 "실패"는 "안 들어갔다"와 같은 말이 아니다. 파일은 다 들어갔는데 완료(226) 답만 못 받을 수 있다. 그대로 실패로 처리하면 **기록 없이 파일이 바뀐다.** 로컬에서 `curl` 로 시험하다 실제로 겪었다 (20번 중 1번, 원인은 모름).

```mermaid
flowchart TB
    Send["STOR 를 보낸 뒤 실패<br/>(답 없음, 끊김, 거절, 크기 다름)"] --> Head["S3 에 HEAD 로 지금 상태를 물음"]
    Head --> Changed{"보내기 전과 달라졌고<br/>크기가 맞나"}
    Changed -- "예" --> Ok["성공으로 봄 → 목록 · 기록<br/>(로그에 경고)"]
    Changed -- "아니요" --> More{"5번 다 물었나"}
    More -- "아니요: 2초 쉼" --> Head
    More -- "예" --> Fail["실패 502, 기록 없음"]
```

- **보내기 전 상태와 비교**하는 이유: 크기만 보면, 원래 있던 파일의 크기가 우연히 같을 때 들어가지 않은 것을 들어갔다고 잘못 기록한다. 그래서 크기·ETag·바뀐 시각을 함께 본다.
- 접속·로그인·폴더 만들기에서 난 실패는 확인하지 않는다. 파일이 바뀌었을 수 없다.
- 보내기 전에 S3 에 물어보지 못하면 보내지 않고 실패로 끝낸다. 아무것도 바뀌지 않은 상태라 안전하다.

내려받기는 바뀐 것이 없다. → `docs/내려받기 방식.md`

## 4. 예시

kim 이 `홍보.mp4` 를 `/영상/2026` 폴더에 올린다. (`base-path` 비움, `files-prefix: files/`)

| 단계 | 값 |
|---|---|
| 서버 디스크 | `{임시 폴더}/123456789.uploading` |
| FTP 경로 | `/영상/2026/홍보.mp4` |
| S3 키 | `files/영상/2026/홍보.mp4` |
| 기록 | 누가 kim, `NEW`, `/영상/2026`, `홍보.mp4` |
| lee 가 내려받기 | `files/영상/2026/홍보.mp4` 를 5분 동안 GET 할 수 있는 주소 |

**FTP 에서 올린 자리와 S3 에서 보는 자리가 같은 곳이어야 한다.** 다르면 올리기는 성공하는데 내려받기가 "없는 파일"이 된다.

| 업체 구조 (예) | `app.ftp.base-path` | `app.s3.files-prefix` |
|---|---|---|
| 로컬: FTP `/` = S3 `files/` | (비움) | `files/` |
| FTP 경로와 S3 키가 같음 | (비움) | (비움. 환경변수로 빈 값을 넣음) |
| FTP `/` = S3 `계정이름/` | (비움) | `계정이름/` |
| FTP `/upload` 에 올려야 하고 S3 키도 `upload/...` | `/upload` | `upload/` |

## 5. 잘못되지 않게 하는 장치

| 걱정 | 막는 방법 | 테스트 (`FtpUploadApiTests`) |
|---|---|---|
| 사용자가 올리다 끊김 | FTP 는 "접속이 끊김 = 파일 끝"이다. 받는 대로 보내면 잘린 파일이 완성본으로 저장되고 변환까지 된다. 그래서 **디스크에 끝까지 받은 뒤** FTP 로 보낸다 | 올리다_끊기면_원래_파일과_기록이_그대로다 |
| 느린 사용자가 FTP 접속을 붙잡음 | 받는 동안에는 FTP 에 접속하지 않는다 | — |
| 줄바꿈이 바뀌어 파일이 깨짐 | 바이너리 방식으로 보낸다 (FTP 기본값은 글자 방식) | FTP_로_올리고_기록된_파일을_S3_주소로_그대로_받는다 |
| 이름에 줄바꿈을 넣어 다른 FTP 명령을 실행 | 제어 글자가 든 이름은 거절한다 | 이름에_줄바꿈을_넣어_FTP_명령을_끼워_넣을_수_없다 |
| 서버 → FTP 구간에서 덜 감 | 보낸 뒤 크기(`SIZE`)를 물어 비교. 다르면 실패, 기록하지 않음 | — |
| 파일은 들어갔는데 완료 답을 못 받음 → 기록 없이 바뀜 | S3 에 물어 확인하고 들어갔으면 기록 (3장) | 완료_답을_못_받아도_저장소에_들어갔으면_기록한다 |
| 안 들어갔는데 들어갔다고 잘못 기록 | 크기만이 아니라 보내기 전 상태와 비교 | 들어가지_않았으면_원래_파일의_크기가_같아도_기록하지_않는다 |
| 설정이 빠짐 | 서버가 켜질 때 바로 오류 | — |
| 서버가 도중에 꺼져 임시 파일이 남음 | 다음에 켜질 때 하루 넘은 것을 지움 | — |

## 6. 규모에서 어떻게 버티나

- **메모리**: 파일을 올려 두지 않는다. 디스크로 흘려보낸다.
- **FTP 접속**: 동시에 `max-connections` 개까지. 60초 기다려도 차례가 안 오면 503 "잠시 후 다시". 서버가 여러 대면 `대수 × max-connections` 가 업체의 접속 한도를 넘지 않아야 한다.
- **디스크**: 동시에 올리는 파일 크기의 합만큼 여유가 있어야 한다. (1GB 를 20명이 동시에 → 20GB)
- **네트워크**: 올리기는 파일 크기 × 2 가 API 서버를 지나간다. 직접 올리기에는 없던 비용이고, 트랜스코딩을 위해 치르는 값이다. 내려받기는 API 를 지나가지 않는다.

## 7. 설정값

| 이름 | 환경변수 | 기본 | 뜻 |
|---|---|---|---|
| `app.storage.upload-via` | `UPLOAD_VIA` | `direct` | `ftp` 면 이 방식 |
| `app.ftp.host` / `port` | `FTP_HOST` / `FTP_PORT` | — / 21 | 업체 FTP 주소 |
| `app.ftp.username` / `password` | `FTP_USERNAME` / `FTP_PASSWORD` | — | 비밀값. Git 에 넣지 않음 |
| `app.ftp.base-path` | `FTP_BASE_PATH` | (비움) | FTP 안에서 올릴 맨 위 폴더 |
| `app.ftp.timeout` | — | 30s | 접속·응답을 기다리는 시간 |
| `app.ftp.max-connections` | `FTP_MAX_CONNECTIONS` | 5 | 동시에 보내는 수 |
| `app.ftp.wait-timeout` | — | 60s | 차례를 기다리는 시간 |
| `app.ftp.result-check-count` / `result-check-interval` | — | 5 / 2s | FTP 가 실패로 끝났을 때 S3 에서 확인하는 횟수와 간격 |
| `app.ftp.temp-folder` | `FTP_TEMP_FOLDER` | 시스템 임시 폴더 | 받아 두는 곳 |
| `app.s3.files-prefix` | `S3_FILES_PREFIX` | `files/` | S3 에서 진짜 파일이 있는 앞머리 |

## 8. 내 PC 에서 해 보기

`dev/ftp/docker-compose.yml` 이 **SFTPGo** 를 띄운다. FTP 로 받은 파일을 도커 SeaweedFS(S3)에 넣어 주는 제품이라 업체 구조를 흉내 낼 수 있다. **트랜스코딩은 흉내 내지 못한다.**

1. `dev/ftp/ftp-users.json.example` 을 `ftp-users.json` 으로 복사하고 `<...>` 를 채운다. (Git 제외)
2. `docker compose -f dev/ftp/docker-compose.yml up -d`
3. `application-local.yaml` 에 `app.storage.upload-via: ftp` 와 `app.ftp` 를 넣는다. (견본 `application-local.yaml.example`)
4. API 서버를 다시 켠다. 로그에 `올리기는 FTP 로 보냅니다: 127.0.0.1:2121` 이 나온다.

되돌리려면 `upload-via: direct`.

## 9. 관련 코드

| 하는 일 | 파일 (`api/src/main/java/com/ftpupdater/api/upload/`) |
|---|---|
| FTP 로 보내기 | `adapter/out/ftp/FtpFileUploader.java` |
| 설정 | `adapter/out/ftp/FtpProperties.java` |
| 포트 | `application/port/out/RelayUploadPort.java`, `StorageFileStatePort.java` |
| S3 에 상태 묻기 | `adapter/out/s3/S3FileStorage.java` 의 `findState` |
| 테스트용 사고 흉내 | `api/src/test/.../TestFtpProxy.java` |
| 길 고르기 (저장) | `application/UploadFileService.java` |
| "서버로 보내세요" 답하기 | `application/DirectUploadService.java` 의 `start` |
| 앱 | `client/.../Services/ApiClient.cs` 의 `UploadFileAsync` |

## 10. 업체에 확인할 것 ⬜

운영에 쓰기 전에 답이 필요하다.

1. FTP `/배포/a.mp4` 로 올리면 **S3 키가 무엇인가** → `base-path`, `files-prefix`
2. FTP 로 올린 뒤 **S3 에서 바로 보이나**, 늦게 보이나 → 늦으면 올리자마자 내려받기가 실패할 수 있다
3. **암호화되는 FTPS** 를 지원하나 → 지금 코드는 일반 FTP 라 비밀번호와 파일이 암호화 없이 간다
4. **변환된 결과**(HLS 등)는 어디에 어떤 이름으로 생기나
5. 임시 이름으로 올리고 **이름을 바꿔도 변환이 시작되나** → 된다면 아래 첫 번째 한계를 없앨 수 있다
6. S3 로 원본을 지우거나 옮기면 변환된 결과는 어떻게 되나
7. 계정당 동시 접속 수, 파일 크기 한도

## 11. 알려진 한계

- **서버 → FTP 구간에서 끊기면 원래 파일이 망가질 수 있다.** 진짜 이름으로 바로 보내기 때문이다. 이때 사용자에게는 실패로 보이고 기록은 남지 않는다. 다시 올리면 고쳐지고, 그대로 두면 대사가 크기 차이를 찾아 알린다. 임시 이름을 쓰지 않은 이유는 업체 확인 5번.
- **대사가 변환 결과를 어긋남으로 알릴 수 있다.** 변환 결과가 `files-prefix` 안에 생기면 "기록 없이 생김"으로 보인다. 업체 확인 4번 뒤에 정한다.
- **성공했을 때는 S3 에서 보이는지 확인하지 않는다.** FTP 서버의 답과 크기만 확인한다. S3 확인은 실패했을 때만 한다.
- **10초(2초 × 5번)보다 늦게 들어오면** 실패로 끝난 뒤 파일이 바뀔 수 있다. 업체가 FTP → S3 를 늦게 옮기는 구조면 업체 확인 2번 답을 보고 간격을 늘린다.
- **잘린 채로 들어간 경우**(크기가 다름)는 실패로 끝나고 기록하지 않는다. 로그와 대사로 찾는다.
- **두 사람이 같은 파일을 같은 크기로 동시에** 올리다 한쪽이 실패하면, 다른 사람이 바꾼 것을 자기 것으로 볼 수 있다. 파일 이름·크기·때가 모두 겹쳐야 해서 드물다고 보고 둔다.
- **5GB 넘는 파일**은 FTP 로 올릴 수는 있지만 옮기기(S3 복사)가 되지 않는다.
- 프로그램의 전송 제한 시간은 1시간이고, 서버가 FTP 로 보내는 시간도 들어간다.
