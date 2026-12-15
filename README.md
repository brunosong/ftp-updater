# FTP Updater

> **누가 · 언제 · 무엇을 · 어디에 · 어떻게** 올렸는지 기록하고 관리하는 업무용 파일 업로드 프로그램
> 파일질라(FTP) 공용 계정으로 올리던 방식을 대신합니다.
> 윈도우 데스크톱 프로그램(C#)과 API 서버(Java Spring)로 이루어져 있습니다.

![메인 화면](docs/images/main.png)

| 업로드 기록 검색 | 기록 한 건 자세히 |
|---|---|
| ![업로드 기록](docs/images/upload-history.png) | ![기록 자세히](docs/images/upload-detail.png) |

| 업로드 대기열 (새로 올림 / 덮어씀) | 로그인 |
|---|---|
| ![업로드 대기열](docs/images/upload-queue.png) | ![로그인](docs/images/login.png) |

---

## 목차

1. [왜 만들었나](#1-왜-만들었나)
2. [전체 구조](#2-전체-구조)
3. [동작 원리 ① 로그인과 토큰](#3-동작-원리--로그인과-토큰)
4. [동작 원리 ② 천만 건을 느리지 않게 보여주기](#4-동작-원리--천만-건을-느리지-않게-보여주기)
5. [API 서버 설계: 모듈 + 헥사고날](#5-api-서버-설계-모듈--헥사고날)
6. [비밀값 관리](#6-비밀값-관리)
7. [실행 방법](#7-실행-방법)
8. [폴더 구조](#8-폴더-구조)
9. [진행 상황](#9-진행-상황)

---

## 1. 왜 만들었나

지금은 담당자들이 파일질라(FTP 프로그램)로 CDN용 파일을 서버에 올리고 있습니다.
여러 사람이 **FTP 계정 하나를 같이 쓰기 때문에**, 파일이 바뀌거나 사라져도 이런 질문에 답할 수 없습니다.

- 이 파일은 **누가** 올렸지?
- **언제** 바뀌었지? 바뀌기 전에는 어떤 파일이었지?
- 어제 오후에 **어떤 파일들이** 올라갔지?
- 잘못 덮어쓴 사람은 **어디서, 어떻게** 올린 거지?

**FTP Updater 의 목적은 모든 업로드를 사람 단위로 기록하고, 그 기록을 관리하는 것입니다.**
파일을 올리는 기능은 그 기록을 남기기 위한 수단입니다.

| 지금 (파일질라 + 공용 계정) | FTP Updater |
|---|---|
| 누가 올렸는지 알 수 없음 | 사람마다 **자기 계정으로 로그인**하고, 모든 업로드에 이름이 남음 |
| 덮어쓰면 이전 파일 정보가 사라짐 | 덮어쓰기도 **기록으로 남아** 이력을 되짚을 수 있음 (삭제 기록은 예정) |
| 저장소 비밀번호가 사용자 PC마다 저장됨 | 저장소 열쇠는 **API 서버만** 가짐. 서버가 발급한 임시 주소로만 올릴 수 있어서 기록이 빠지지 않음 |
| 파일 정보 약 **천만 건**을 한눈에 보기 어려움 | 폴더 단위로 나눠서, 필요한 만큼만 불러와 보여줌 |

### 남기는 기록

업로드 한 건마다 다음 내용을 서버 DB(`upload_record` 테이블)에 남깁니다.

| 항목 | 예시 | 무엇을 알 수 있나 |
|---|---|---|
| **누가** | `hong` (홍길동) | 로그인한 계정 (토큰에서 꺼내므로 위조 불가) |
| **언제** | `2026-12-15 14:03:21` | 서버 시각 기준 (사용자 PC 시계와 무관) |
| **무엇을** | `banner_main.jpg`, 2.4 MB, 파일 해시 | 같은 이름이라도 내용이 바뀌었는지 해시로 구분 |
| **어디에** | `/images/banner` | 올린 폴더 |
| **어떻게** | 새로 올림 / 덮어씀, 접속 IP, 프로그램 버전 | 어떤 작업이었는지, 어디서 했는지. 덮어씀은 서버가 "같은 폴더·같은 이름으로 성공한 업로드가 있었나"로 판단 |
| **결과** | 성공 / 실패 (실패 이유) | 중간에 실패한 업로드도 추적 |

### 기록이 빠지지 않게 하는 방법

사용자 PC에는 저장소 열쇠(비밀번호)가 없습니다. 파일을 올리려면 **먼저 서버에 알려야** 하고, 그때 기록이 남습니다.
저장소는 설정(`app.storage.type`)으로 고르며, 종류에 따라 파일이 가는 길이 다릅니다.

| 저장소 | 용도 | 파일이 가는 길 | 서버 부담 |
|---|---|---|---|
| **S3 방식 오브젝트 스토리지** (`s3`) | 운영 | 프로그램 → **저장소에 직접** (서버가 발급한 임시 업로드 주소) | 기록과 확인만 |
| **SFTP** (`sftp`) | NAS 등 개발·시험 | 프로그램 → API 서버 → SFTP | 파일을 받아서 전달 |

#### 운영: S3 방식 (Presigned URL)

```mermaid
sequenceDiagram
    autonumber
    participant C as 프로그램 (C#)
    participant A as API 서버
    participant D as DB
    participant S as 오브젝트 스토리지 (S3 방식)

    C->>C: 파일 크기, SHA-256 해시 계산
    C->>A: POST /api/uploads<br/>"banner.jpg(해시 ...) 를 /images/banner 에 올려요" (토큰 포함)
    A->>A: 토큰으로 누구인지, 접속 IP, 서버 시각 확인
    A->>D: 기록 생성: 누가·언제·무엇을·어디에·어떻게 (상태: 업로드 중)
    A-->>C: 기록 번호 + 임시 업로드 주소 (15분, 이 파일·이 해시만)
    C->>S: 임시 주소로 직접 PUT (서버를 거치지 않음)
    S->>S: 받은 내용의 해시 = 주소에 서명된 해시?<br/>다르면 거부 (기존 파일 그대로)
    C->>A: POST /api/uploads/{번호}/complete "다 올렸어요"
    A->>S: 파일이 있는지, 크기·해시가 맞는지 확인
    alt 맞음
        A->>D: 기록 완료 + 파일 목록 갱신 (올린 사람)
    else 없음 / 다름
        A->>D: 기록 실패 (이유)
    end
    A-->>C: 결과
```

- **파일이 API 서버를 거치지 않습니다.** 큰 파일이 많아도 서버는 기록과 확인만 해서 부담이 없습니다.
- **임시 업로드 주소는 서버만 만들 수 있습니다.** 주소에는 서명이 들어 있어서 파일 위치, 유효 시간(15분), **파일 해시**, 파일 종류(Content-Type)를 바꾸면 저장소가 거부합니다. 저장소 열쇠는 서버에만 있습니다.
- **"완료"는 서버가 정합니다.** 프로그램이 "다 올렸어요" 해도, 서버가 저장소에서 파일·크기·해시를 직접 확인한 뒤에만 완료로 기록합니다.
- 파일 종류는 서버가 확장자로 정해서 서명에 넣습니다. CDN 이 `.png` 를 이미지로 내보낼 수 있게 하기 위해서입니다.
- AWS S3, 네이버 클라우드, Cloudflare R2, MinIO 등 **S3 방식이면 설정(주소·열쇠)만 바꿔서** 씁니다.

#### 개발·시험: SFTP (NAS)

SFTP 에는 임시 업로드 주소 기능이 없어서, 파일은 API 서버를 거칩니다. (`PUT /api/uploads/{번호}/content`)

- 서버는 받는 대로 **임시 이름으로 저장**하고(메모리에 쌓지 않음), 해시가 맞으면 진짜 이름으로 바꿉니다. 끊기거나 틀리면 임시 파일만 지워서 기존 파일은 그대로입니다.
- 서버는 **SFTP 서버의 지문(host key fingerprint)을 확인**하고 접속합니다. 설정한 지문과 다른 서버에는 비밀번호도 파일도 보내지 않습니다.

두 방식 모두 파일 이름과 폴더에 `..` 같은 값은 받지 않아서, 정해진 폴더 밖으로 파일을 쓸 수 없습니다.

### 기록을 믿을 수 있게 하는 규칙

| 규칙 | 이유 |
|---|---|
| "누가"는 토큰에서, "어디서(IP)"는 접속 정보에서 **서버가 직접** 꺼냄 | 클라이언트가 보낸 이름을 믿으면 다른 사람인 척할 수 있음 |
| "언제"는 **서버 시각** | 사용자 PC 시계는 틀리거나 바꿀 수 있음 |
| 파일 내용은 **시작한 본인만** 보낼 수 있음 (다른 사람이면 403) | 남의 기록에 파일을 끼워 넣을 수 없게 |
| 받은 내용의 해시가 처음 알린 해시와 다르면 **저장하지 않고 실패로 기록** | 기록과 실제 파일이 항상 일치하도록 |
| 한 번 끝난 기록은 **다시 바꿀 수 없음** (409) | 완료된 기록을 나중에 실패로 고치는 등의 조작 방지 |
| 파일 해시(SHA-256)를 함께 기록 | 같은 이름이라도 내용이 바뀌었는지, 어떤 내용이 올라갔는지 확인 |

### 기록 검색

`GET /api/uploads` 로 사람·폴더·파일 이름·기간 조건을 섞어서 최근 것부터 찾습니다.

- 폴더 조건은 하위 폴더까지 포함합니다. (`/images` → `/images/banner` 도 나옴)
- 기록이 쌓여도 느려지지 않게, 파일 목록과 같은 **키셋 페이징**(`beforeId`)을 씁니다. ([4장](#4-동작-원리--천만-건을-느리지-않게-보여주기))
- 자주 찾는 조건(폴더+파일 이름, 사람, 시각)에는 DB 인덱스를 걸었습니다.

---

## 2. 전체 구조

```mermaid
flowchart LR
    subgraph PC["사용자 PC"]
        Client["FTP Updater 프로그램<br/>(C# WinForms)"]
    end

    subgraph Server["서버"]
        API["API 서버<br/>(Java Spring Boot)"]
        DB[("DB<br/>업로드 기록<br/>파일 정보 천만 건<br/>사용자 계정")]
    end

    Storage[("오브젝트 스토리지 (S3 방식)<br/>또는 SFTP(NAS)<br/>실제 파일")]
    CDN["CDN"]

    Client -- "로그인, 폴더·파일 목록, 업로드 기록, 파일 내용<br/>(HTTP)" --> API
    API --> DB
    Client -- "파일 내용 (임시 업로드 주소, S3)" --> Storage
    API -- "확인·목록 훑기 (열쇠는 서버만 가짐)<br/>SFTP 는 파일 전달도" --> Storage
    Storage --> CDN
```

**프로그램은 DB에 직접 연결하지 않고, 반드시 API 서버를 거칩니다.**

- DB 비밀번호를 사용자 PC에 둘 필요가 없습니다.
- "이 사람이 이 폴더를 봐도 되는가" 같은 규칙을 서버 한곳에서 지킬 수 있습니다.
- DB를 바꾸거나 옮겨도 프로그램을 다시 배포할 필요가 없습니다.

| 구분 | 기술 |
|---|---|
| 데스크톱 프로그램 | C# · .NET 10 · WinForms |
| API 서버 | Java 21 · Spring Boot 4.2 · Spring Security · Spring Data JPA · **Spring Modulith** |
| 인증 | JWT (HS256), 비밀번호는 BCrypt로 암호화 |
| DB | H2 (개발용) → 운영 DB로 교체 예정 |
| 파일 저장소 | S3 방식 오브젝트 스토리지 (AWS SDK v2, Presigned URL) · SFTP (Apache MINA SSHD) |
| 테스트 | JUnit 5 · MockMvc · ArchUnit (구조 규칙 검사) · 가짜 SFTP 서버 (Apache MINA SSHD) · Testcontainers (Docker 로 S3 방식 저장소 RustFS) |

---

## 3. 동작 원리 ① 로그인과 토큰

로그인 방식은 **토큰(JWT)**입니다. 서버는 "누가 로그인했는지"를 따로 기억하지 않고(세션 없음), 로그인할 때 **서명된 출입증(토큰)**을 줍니다. 이후 요청마다 프로그램이 그 토큰을 보여주는 방식입니다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant C as 프로그램 (C#)
    participant A as API 서버 (Spring)
    participant D as DB

    U->>C: 아이디/비밀번호 입력
    C->>A: POST /api/auth/login
    A->>D: 아이디로 사용자 찾기
    D-->>A: 사용자 정보 (암호화된 비밀번호)
    A->>A: BCrypt로 비밀번호 비교
    A->>A: JWT 토큰 만들기 (8시간 유효, 비밀키로 서명)
    A-->>C: { accessToken, expiresAt, displayName }
    C->>C: 토큰을 메모리에 보관 (파일에 저장하지 않음)

    Note over C,A: 이후 모든 요청
    C->>A: GET /api/... <br/>Authorization: Bearer 토큰
    A->>A: 서명과 만료 시간 확인
    A-->>C: 결과 (토큰이 틀리면 401)
```

### 토큰 안에는 무엇이 들었나

JWT는 `머리.내용.서명` 세 부분으로 된 문자열입니다. 내용 부분은 이렇게 생겼습니다.

```json
{
  "iss": "ftpupdater-api",
  "sub": "admin",
  "uid": 1,
  "name": "관리자",
  "iat": 1765760000,
  "exp": 1765788800
}
```

내용은 누구나 읽을 수 있지만, **서버 비밀키로 만든 서명** 때문에 고칠 수는 없습니다. 내용을 한 글자라도 바꾸면 서명이 맞지 않아 서버가 거절합니다.

### 보안에서 신경 쓴 점

| 내용 | 이유 |
|---|---|
| 없는 아이디도, 틀린 비밀번호도 **같은 메시지**로 응답 | 공격자가 어떤 아이디가 있는지 알아낼 수 없게 |
| 없는 아이디일 때도 가짜 비밀번호를 BCrypt로 비교 | 응답 시간 차이로도 아이디가 있는지 알 수 없게 |
| 비밀번호는 BCrypt로 바꿔서 저장 | DB가 유출돼도 원래 비밀번호를 알 수 없게 |
| 토큰은 메모리에만 보관 | 프로그램을 끄면 사라짐. PC에 남지 않음 |
| 로그에 비밀번호·토큰을 남기지 않음 | 로그 파일이 유출돼도 안전하게 |

---

## 4. 동작 원리 ② 천만 건을 느리지 않게 보여주기

천만 건을 한 번에 불러오면 서버, 네트워크, 프로그램이 모두 멈춥니다. 그래서 세 가지를 합니다.

1. 목록은 저장소가 아니라 **서버 DB**에서 읽습니다.
2. 폴더는 **펼칠 때** 불러옵니다.
3. 파일은 **스크롤할 때 200개씩** 불러옵니다.

### 목록은 저장소가 아니라 DB에서

저장소에 폴더 목록을 물으면 SFTP 는 그 폴더의 파일을 **한꺼번에 전부**, S3 는 1,000개씩 끊어서 보내 줍니다. 5만 개 폴더를 열 때마다 5만 개를 받아야 하고, 이름 검색도 안 됩니다.
그래서 저장소에 있는 파일 목록을 서버 DB(`stored_file`, `stored_folder` 테이블)에 두고, 화면은 DB에서 읽습니다.

| 언제 | DB 목록이 바뀌는 방법 |
|---|---|
| 이 프로그램으로 업로드 | 업로드가 끝나는 순간 서버가 바로 반영 (**올린 사람**도 함께) |
| 파일질라 등 다른 경로로 바뀜 | **동기화**: 서버가 저장소 전체를 한 번 훑어서 맞춤 (탐색기 위 ⟳ 동기화 버튼) |

동기화는 저장소를 폴더 하나씩 읽으며 DB와 비교합니다.

- DB에 없는 파일 → 추가 ("올린 사람: 기록 없음")
- 크기나 수정 시각이 다른 파일 → **이 프로그램을 거치지 않고 바뀐 것**. 올린 사람 기록을 지우고 서버 로그에 경고를 남깁니다.
- 저장소에서 사라진 파일·폴더 → 목록에서 뺌
- 숨김 파일, 업로드 중인 임시 파일, 시놀로지 NAS 시스템 폴더(`@eaDir`, `#recycle`)는 건너뜀

업로드할 때 저장소에 적힌 수정 시각을 그대로 DB에 저장해 두기 때문에, 이 프로그램으로 올린 파일은 동기화해도 "바뀜"으로 오해하지 않습니다.
처음 쓸 때 동기화를 한 번 하면 기존 파일이 모두 목록에 들어옵니다. (시험: NAS 폴더 128개, 파일 384개 → 약 4초)

### 단계 1: 폴더는 펼칠 때 불러오기

```
처음 화면         "images" 를 펼치면          "product" 를 펼치면
▸ images         ▾ images                   ▾ images
▸ videos           ▸ banner                   ▸ banner
  documents        ▸ product       ──▶        ▾ product
                 ▸ videos                         2026
                   documents                      2025
```

처음에는 맨 위 폴더만 불러옵니다. 하위 폴더는 **사용자가 펼칠 때** 그 폴더 것만 서버에 요청합니다.
(하위 폴더가 있으면 "불러오는 중..." 이라는 임시 항목을 넣어 두어서, 아직 불러오지 않았어도 ▸ 표시가 보이게 합니다.)

### 단계 2: 파일은 스크롤할 때 200개씩 (키셋 페이징)

폴더를 누르면 파일 200개만 불러오고, 목록 바닥 근처까지 스크롤하면 다음 200개를 이어서 불러옵니다.

이때 "몇 번째 페이지"가 아니라 **"마지막으로 본 파일 이름 다음부터"**를 요청합니다. (`GET /api/files?folderPath=/images&afterName=banner_0200.jpg`)

```sql
-- ✗ 페이지 번호 방식: 뒤로 갈수록 느려짐 (앞의 49,800건을 다 세고 버림)
SELECT * FROM stored_file WHERE folder_path = '/images' ORDER BY file_name LIMIT 200 OFFSET 49800;

-- ✓ 키셋 방식: 몇 번째든 항상 빠름 (인덱스로 바로 그 위치를 찾음)
SELECT * FROM stored_file WHERE folder_path = '/images' AND file_name > :마지막_파일_이름 ORDER BY file_name LIMIT 200;
```

`(folder_path, file_name)` 은 겹칠 수 없는 값(UNIQUE)이라 인덱스가 있고, 첫 페이지든 2만 번째 페이지든 걸리는 시간이 거의 같습니다.

---

## 5. API 서버 설계: 모듈 + 헥사고날

### 큰 단위: Spring Modulith 모듈

서버를 기능별 **모듈**로 나누고, 모듈끼리는 **정해진 공개 창구로만** 대화하게 했습니다.

```mermaid
flowchart LR
    auth["🔐 auth (인증)<br/>로그인, 토큰 발급, 보안 설정"]
    user["👤 user (사용자)<br/>계정 저장, 비밀번호 확인"]
    upload["📝 upload (업로드 기록)<br/>누가·언제·무엇을 기록, 검색"]
    common["🧰 common (공통)<br/>오류 응답, 요청 로그"]

    auth -- "UserAuthentication<br/>(공개 인터페이스만)" --> user
    auth --> common
    upload --> common
```

- `auth` 는 `user` 의 DB 테이블이나 내부 클래스를 **모릅니다.** `user` 가 공개한 `UserAuthentication` 인터페이스만 씁니다.
- `upload` 는 다른 모듈을 쓰지 않습니다. "누가"는 Spring Security 가 검증한 토큰에서 바로 꺼냅니다.
- 이 규칙은 각 모듈의 `package-info.java` 에 적혀 있고, **테스트(`ModularityTests`)가 자동으로 검사**합니다. 규칙을 어기면 테스트가 실패합니다.

### 모듈 안쪽: 헥사고날 아키텍처

모듈 안은 "업무 규칙"을 가운데 두고 바깥 기술(웹, DB, 암호화)을 갈아 끼울 수 있게 나눴습니다.

```mermaid
flowchart LR
    subgraph IN["adapter/in (들어오는 쪽)"]
        Web["AuthController<br/>HTTP 요청"]
        Startup["InitialAdminRunner<br/>서버 시작 시"]
    end

    subgraph CORE["가운데 (스프링·DB를 모름)"]
        App["application/<br/>유스케이스<br/>(LoginService 등)"]
        Domain["domain/<br/>User<br/>(순수 자바)"]
    end

    subgraph OUT["adapter/out (나가는 쪽)"]
        JPA["UserPersistenceAdapter<br/>DB 저장"]
        BC["BCryptPasswordHasher<br/>비밀번호 암호화"]
        JWT["JwtTokenIssuer<br/>토큰 만들기"]
    end

    Web --> App
    Startup --> App
    App --> Domain
    App -- "port/out (인터페이스)" --> JPA
    App -- "port/out" --> BC
    App -- "port/out" --> JWT
```

| 폴더 | 하는 일 | 예시 |
|---|---|---|
| `domain/` | 업무 규칙. 스프링도 DB도 모르는 순수 자바 | `User.canLogIn()` |
| `application/` | 유스케이스("로그인한다")와 **포트**(필요한 기능의 인터페이스) | `LoginService`, `LoadUserPort` |
| `adapter/in/` | 바깥 → 안. 요청을 받아 유스케이스 호출 | `AuthController` |
| `adapter/out/` | 안 → 바깥. 포트를 실제 기술로 구현 | `UserPersistenceAdapter` (JPA) |

**좋은 점:** DB를 바꾸면 `adapter/out` 만 바꾸면 되고, 업무 규칙(`domain`, `application`)은 그대로입니다.
이 규칙도 **ArchUnit 테스트(`HexagonalArchitectureTests`)가 자동 검사**합니다. 예를 들어 `domain` 이 스프링을 가져다 쓰면 테스트가 실패합니다.

### 요청 로그

모든 요청에 짧은 요청 번호를 붙여서, 한 요청에서 나온 로그를 묶어 볼 수 있습니다.

```
INFO  [a1b2c3d4] UserAuthenticationService : 로그인 성공: admin (관리자)
INFO  [a1b2c3d4] http                      : HTTP POST /api/auth/login -> 200 (305ms) from 127.0.0.1
WARN  [e5f6a7b8] UserAuthenticationService : 로그인 실패 - 비밀번호 틀림: admin
WARN  [e5f6a7b8] http                      : HTTP POST /api/auth/login -> 401 (298ms) from 127.0.0.1
```

---

## 6. 비밀값 관리

**비밀값(JWT 비밀키, 관리자 비밀번호, DB 비밀번호, 저장소 열쇠·비밀번호)은 Git에 올리지 않습니다.**

| 파일 | Git | 내용 |
|---|---|---|
| `application.yml` | ✅ 올림 | 비밀값 자리만 `${JWT_SECRET}` 처럼 비워 둠 |
| `application-local.yaml` | ❌ 제외 (`.gitignore`) | 내 PC 전용 실제 비밀값 |
| `application-local.yaml.example` | ✅ 올림 | 위 파일을 만들기 위한 견본 |
| 운영 서버 | — | 환경변수로 넣음 (`JWT_SECRET`, `INIT_ADMIN_PASSWORD`, `DB_URL`, `S3_SECRET_KEY`, `SFTP_PASSWORD` …) |

배포용 jar 파일을 만들 때도 `application-local.yaml` 은 빠지도록 `build.gradle` 에 설정해 두었습니다.

---

## 7. 실행 방법

### 준비물

- Java 21
- Windows + .NET 10 SDK (프로그램 화면 수정은 Visual Studio Community 권장)

### ① API 서버

```bash
cd api

# 1) 내 PC 전용 설정 파일 만들기 (처음 한 번)
cp src/main/resources/application-local.yaml.example src/main/resources/application-local.yaml
#    → 파일을 열어 JWT 비밀키, 관리자 비밀번호, 저장소(S3 또는 SFTP) 접속 정보를 채웁니다.
#      비밀키 만들기 (PowerShell):
#      [Convert]::ToBase64String((1..48 | % { Get-Random -Max 256 }))

# 2) 서버 실행 (http://localhost:18090)
./gradlew bootRun

# 테스트 (모듈 규칙 + 헥사고날 규칙 + 로그인 API + 업로드 API(S3, SFTP) + 파일 목록·동기화, 55개)
#   가짜 SFTP 서버와, Docker 로 S3 방식 저장소(RustFS)를 직접 띄워서 실제 업로드까지 확인합니다.
#   → Docker 가 켜져 있어야 합니다.
./gradlew test
```

처음 실행하면 설정 파일에 적은 비밀번호로 관리자 계정(`admin`)이 자동으로 만들어집니다.

**(SFTP 를 쓸 때) SFTP 서버 지문 넣기 (처음 한 번):** `host-key-fingerprint` 를 비워 둔 채 업로드를 한 번 해 보면, 서버가 접속을 거부하면서 로그에 이렇게 알려줍니다.

```
WARN SftpFileStorage : SFTP 서버 지문이 설정되지 않아 접속을 거부합니다. sftp.example.com/1.2.3.4:22 의 지문은 SHA256:ufZN7H... 입니다.
```

저장소 담당자에게 받은 지문과 같은지 확인한 뒤 그 값을 `host-key-fingerprint` 에 넣습니다.
(확인하지 않고 아무 서버나 믿으면, 가짜 서버에 비밀번호와 파일을 보낼 수 있습니다)

### ② 데스크톱 프로그램

```bash
dotnet run --project client/FtpUpdater.Client/FtpUpdater.Client
```

또는 Visual Studio로 `client/FtpUpdater.Client/FtpUpdater.Client.slnx` 를 열고 F5.
서버 주소는 `appsettings.json` 의 `ApiBaseUrl` 에서 바꿀 수 있습니다.

### API 직접 호출해 보기

```bash
# 로그인 → 토큰 받기
curl -X POST http://localhost:18090/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"admin","password":"<설정한 비밀번호>"}'

# 토큰으로 내 정보 보기
curl http://localhost:18090/api/auth/me -H "Authorization: Bearer <받은 토큰>"
```

| 메서드 | 주소 | 설명 | 토큰 필요 |
|---|---|---|---|
| POST | `/api/auth/login` | 로그인, 토큰 발급 | ✗ |
| GET | `/api/auth/me` | 로그인한 사용자 정보 | ✓ |
| POST | `/api/uploads` | 업로드 시작 → 기록 생성 (업로드 중) | ✓ |
| POST | `/api/uploads/{id}/complete` | (S3) 저장소에 직접 올린 뒤 "다 올렸어요" → 서버가 저장소에서 크기·해시 확인 후 완료 (본인만) | ✓ |
| PUT | `/api/uploads/{id}/content` | (SFTP) 파일 내용 보내기 (`application/octet-stream`) → 서버가 저장, 해시 확인 후 완료 (본인만) | ✓ |
| POST | `/api/uploads/{id}/fail` | 내 PC 쪽 문제로 못 보낼 때 실패로 기록, 이유 포함 (본인만) | ✓ |
| GET | `/api/uploads?username=&folderPath=&fileName=&from=&to=&beforeId=&size=` | 기록 검색 (최근 것부터, 최대 100건씩) | ✓ |
| GET | `/api/folders?parentPath=/` | 하위 폴더 목록 (파일 수, 하위 폴더 여부 포함) | ✓ |
| GET | `/api/files?folderPath=&afterName=&size=` | 파일 목록 (이름순, 최대 500건씩, 올린 사람 포함) | ✓ |
| POST | `/api/files/sync` | 저장소 전체를 훑어 목록 맞추기 (한 번에 하나만) | ✓ |

---

## 8. 폴더 구조

```
ftp-updater/
├─ api/                                  Java Spring Boot API 서버
│  └─ src/main/java/com/ftpupdater/api/
│     ├─ ApiApplication.java             시작점 (@Modulithic)
│     ├─ auth/                           🔐 인증 모듈
│     │  ├─ application/                    LoginService, port/in, port/out
│     │  ├─ adapter/in/web/                 AuthController (HTTP)
│     │  ├─ adapter/out/jwt/                JwtTokenIssuer (토큰 만들기)
│     │  └─ config/                         SecurityConfig (보안 규칙)
│     ├─ user/                           👤 사용자 모듈
│     │  ├─ UserAuthentication.java         다른 모듈에 공개하는 창구
│     │  ├─ domain/                         User (순수 자바)
│     │  ├─ application/                    유스케이스, 포트
│     │  └─ adapter/                        DB 저장, BCrypt
│     ├─ upload/                         📝 업로드 모듈 (기록, 저장, 파일 목록)
│     │  ├─ domain/                         UploadRecord (기록 규칙), StoredFile (저장소의 파일 한 개)
│     │  ├─ application/                    UploadRecordService, FileCatalogService (목록·동기화), 포트
│     │  ├─ adapter/in/web/                 UploadController, FileController (HTTP)
│     │  ├─ adapter/out/persistence/        DB 저장, 검색 쿼리
│     │  ├─ adapter/out/s3/                 S3FileStorage (임시 업로드 주소, 파일 확인, 훑기) — 운영
│     │  └─ adapter/out/sftp/               SftpFileStorage (SFTP 저장·훑기, 서버 지문 확인) — NAS
│     └─ common/                         🧰 공통 (오류 응답, 요청 로그)
│
├─ client/FtpUpdater.Client/FtpUpdater.Client/   C# 데스크톱 프로그램
│  ├─ Program.cs                         시작점: 로그인 창 → 메인 화면
│  ├─ LoginForm.cs / .Designer.cs        로그인 창 (동작 / 모양)
│  ├─ Form1.cs / .Designer.cs            메인 화면 (동작 / 모양): 폴더·파일 목록, 동기화, 업로드
│  ├─ UploadHistoryForm.cs / .Designer.cs  업로드 기록 검색 창
│  ├─ Services/ApiClient.cs              서버 호출은 전부 여기
│  └─ Models/                            FolderItem, FileItem
│
├─ docs/images/                          README 스크린샷
└─ CLAUDE.md                             코드 작성 규칙
```

### 코드 작성 원칙

이 프로젝트는 **처음 보는 사람이 위에서 아래로 읽으면 이해되는 코드**를 목표로 합니다. ([CLAUDE.md](CLAUDE.md))

- 주석과 메시지는 한국어로 쓰고, 이름은 줄이지 않습니다.
- 한 메서드는 한 가지 일만 하고, 중첩은 2단계까지만 씁니다.
- 프로그램 화면의 색·배치는 Visual Studio 디자이너 파일(`*.Designer.cs`)에만 두고, 화면 코드에는 동작만 둡니다.

---

## 9. 진행 상황

- [x] 화면 구성 (VS Code 스타일 어두운 테마)
- [x] 로그인 (Spring Security + JWT, BCrypt)
- [x] API 모듈 구조 (Spring Modulith + 헥사고날) 및 구조 규칙 자동 테스트
- [x] 비밀값 분리 (Git 제외, 환경변수)
- [x] **업로드 기록** (누가·언제·무엇을·어디에·어떻게, 덮어씀 판단, 파일 해시) — 이 프로그램의 핵심
- [x] 기록 조회 화면 (사람별·폴더별·파일 이름·기간 검색, 자세히 보기)
- [x] **실제 파일 전송** — 운영: S3 방식 저장소에 직접(Presigned URL, 해시 서명) / NAS: API 서버 → SFTP
- [x] **폴더/파일 목록** (서버 DB, 키셋 페이징, 올린 사람 표시, 저장소 동기화로 기록 없는 변경 찾기)
- [ ] 파일 하나의 변경 이력 보기 (같은 파일의 이전 버전들)
- [ ] 사용자 관리 (계정 추가·비활성화, 폴더별 권한)
- [ ] 운영 DB 연결
- [ ] 큰 파일 조각 업로드 (S3 멀티파트: 끊기면 실패한 조각만 다시)
- [ ] 운영 오브젝트 스토리지 정하고 연결 (지금은 S3 방식 시험 저장소로 확인)
