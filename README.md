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

## 설계 자료

| 문서 | 내용 |
|---|---|
| [docs/아키텍처-1단계.md](docs/아키텍처-1단계.md) | **지금 구조 그림 전부**: 구성도, 신뢰 경계, 로그인·올리기·내려받기·지우기·옮기기·목록·검색 흐름, 접속 보관함, 모듈·헥사고날, ERD·파티션, UTC, 오류 코드, 알려진 한계 |
| [docs/아키텍처-2단계.md](docs/아키텍처-2단계.md) | **S3 직접 올리기**: 허가증 주소로 저장소에 직접, 받는 자리 + 서버 마무리, 신뢰 경계, 정리 작업, 아직 서버를 지나가는 것, **저장소 점검**(초기 가져오기·매일 밤 대사, 1억 개를 조각으로) |
| [docs/폴더 목록 방식.md](docs/폴더%20목록%20방식.md) | **폴더 목록**: 하위 폴더를 200개씩, 볼 수 있는 것만. 파일 수를 미리 세어 두기, 틀리지 않게 하는 장치, 속도 측정 |
| [docs/스캔 방식.md](docs/스캔%20방식.md) | **스캔(가져오기)**: 저장소에 있는데 안 보이는 파일을 목록에 넣기. 데스크톱 [폴더 갱신], 저장소 전체 초기 가져오기, 조각으로 나눠 이어서 하기 |
| [docs/대사 방식.md](docs/대사%20방식.md) | **대사**: 저장소와 목록이 어긋난 곳(기록 없이 생김·사라짐·바뀜) 찾기, 두 단계, 주 1회 자동, 잘못 알리지 않는 장치 |
| [docs/내려받기 방식.md](docs/내려받기%20방식.md) | **내려받기**: S3 면 서버가 기록 후 5분짜리 주소, 저장소에서 바로 받기. 기록 시점, 크기 확인, 진행 표시 |
| [docs/FTP 올리기 방식.md](docs/FTP%20올리기%20방식.md) | **FTP 올리기**: 트랜스코딩이 되도록 서버가 업체 FTP 로 보내고, 내려받기는 S3 주소로. 끊김 대비, **완료 답을 못 받았을 때 S3 로 확인**, 설정, 로컬 시험, 업체에 확인할 것 |
| [docs/FTP 직접 올리기 방식.md](docs/FTP%20직접%20올리기%20방식.md) | **FTP 직접 올리기**: 로그인할 때 접속 정보를 받아 앱이 업체 FTP 로 바로. 서버가 저장소에서 확인하고 기록, 완료를 못 알린 것 찾기, 비밀번호 다루는 방법 |
| [docs/트랜스코딩 올리기 방법 비교.md](docs/트랜스코딩%20올리기%20방법%20비교.md) | **트랜스코딩 올리기 방법 비교**: NCP 트래픽 요금, 검토한 안 일곱 가지, 앱이 업체 FTP 로 직접 올리기로 한 이유와 지킬 것, 설계 초안 |
| [docs/올리기 마무리 방식.md](docs/올리기%20마무리%20방식.md) | **올리기 마무리**: 일반 접속에서 "다 올렸어요" 뒤에 일어나는 일. 먼저 적어 두기, 끊겨도 이어서 끝내고 빠진 기록 채우기 |
| [docs/삭제 방식.md](docs/삭제%20방식.md) | **삭제**: 지우기 전에 먼저 적어 두기, 중간에 끊겨도 빠진 기록을 채우기 |
| [docs/옮기기 방식.md](docs/옮기기%20방식.md) | **옮기기**: 옮기기 전에 먼저 적어 두기, 끊기면 파일이 있는 자리를 보고 목록과 기록 맞추기, S3 폴더 마저 옮기기 |
| [docs/이벤트 보내기 방식.md](docs/이벤트%20보내기%20방식.md) | **이벤트 보내기**: 워커가 꺼내고 한꺼번에 보내고 다시 보내는 순서, 속도 측정, 안전장치, 설정 |
| [docs/기록 검색 방식.md](docs/기록%20검색%20방식.md) | **기록 검색**: 기간은 최대 한 달, 파일 하나의 이력은 전체 기간. 이유와 속도 측정 결과 |
| [docs/관리자 서버 방식.md](docs/관리자%20서버%20방식.md) | **관리자 서버**(`admin-api/`): 관리자만 쓰는 기능, api 와 나눠 맡은 일, 토큰 확인 |
| [docs/로그인 방식.md](docs/로그인%20방식.md) | **로그인 (IdP)**: 데스크톱까지 만듦, 관리자 페이지가 남음. 신분 확인은 IdP, 토큰은 우리 서버. 순서 그림, 회원 표 바꾸기, 미리 시험한 결과, 만드는 순서 |
| [docs/계정 관리 방식.md](docs/계정%20관리%20방식.md) | **계정 관리**: 추가·비활성화·비밀번호 초기화, 받은 토큰을 바로 막는 방법, 계정 변경 기록 |
| [docs/폴더 권한 방식.md](docs/폴더%20권한%20방식.md) | **폴더 권한**: 폴더 권한을 만들어 그룹에 주기, 허용한 폴더만 쓰기, 요청마다 확인, 관리자 정하기·빼기, 그룹·권한 변경 기록 |
| [docs/접속 고르기 방식.md](docs/접속%20고르기%20방식.md) | **접속 고르기**: 일반(저장소로 바로) / 트랜스코딩(업체 FTP). 고르는 때, 폴더 권한마다 허용, 기록에 남기기 |
| [docs/이벤트 관리 화면 방식.md](docs/이벤트%20관리%20화면%20방식.md) | **이벤트 관리 화면**: 보낼 곳 등록, 시험 보내기, 켜고 끄기, 못 보낸 이벤트 다시 보내기·버리기, 인증 키 숨기기 |
| [docs/이벤트 표 설계.md](docs/이벤트%20표%20설계.md) | **이벤트 표**: 표 다섯 개의 모양과 그렇게 정한 이유, 빈칸 |
| [docs/설계-결정-기록.md](docs/설계-결정-기록.md) | **왜 이렇게 만들었나**: 결정과 버린 대안, 타임라인, 문제 해결 기록 |
| [docs/파일-전송-구조.md](docs/파일-전송-구조.md) | 1단계 중계 방식에서 API 부하 줄이기, "NAS 계정을 건네주면?"·SFTP 프록시·NAS 감사 로그 비교, 발레 키(Valet Key) 패턴의 계보 → 2단계 S3 직접 업로드(Presigned URL) |
| [docs/대용량-준비.md](docs/대용량-준비.md) | 표마다 1억 줄 대비 체크리스트와 설정값 |
| [docs/계획-NAS-감사-로그.md](docs/계획-NAS-감사-로그.md) | (계획) 사용자는 NAS 에 직접, 기록은 NAS 가 보내는 로그로 — 조사·설계·만들기 단계 |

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
| 덮어쓰면 이전 파일 정보가 사라짐 | 덮어쓰기·삭제·옮기기도 **기록으로 남아** 이력을 되짚을 수 있음 |
| 저장소 비밀번호가 사용자 PC마다 저장됨 | 저장소 열쇠는 **API 서버만** 가짐. 모든 파일 작업이 API 를 지나가서 기록이 빠지지 않음 |
| 파일 정보 약 **천만 건**을 한눈에 보기 어려움 | 폴더 단위로 나눠서, 필요한 만큼만 불러와 보여줌 |

### 남기는 기록

작업 한 건마다 다음 내용을 서버 DB(`file_record` 테이블, 월 단위 파티션)에 남깁니다.

| 항목 | 예시 | 무엇을 알 수 있나 |
|---|---|---|
| **누가** | `hong` (홍길동) | 로그인한 계정 (토큰에서 꺼내므로 위조 불가) |
| **언제** | `2026-12-15 14:03:21` | 서버 시각 기준 (사용자 PC 시계와 무관) |
| **무엇을** | `banner_main.jpg`, 2.4 MB | 파일 이름과 크기 |
| **어디에** | `/images/banner` | 올린 폴더 |
| **어떻게** | 새로 올림 / 덮어씀 / 내려받음 / 삭제 / 옮김(원래 폴더 → 새 폴더, 작업 번호), 접속 IP, 프로그램 버전 | 어떤 작업이었는지, 어디서 했는지. 덮어씀은 서버가 "목록(DB)에 같은 폴더·같은 이름 파일이 있었나"로 판단 |

### 기록이 빠지지 않게 하는 방법

사용자 PC에는 저장소 열쇠(비밀번호)가 없습니다. **올리기·내려받기·삭제는 모두 API 서버를 거치고**, 서버가 작업을 끝낸 뒤 기록을 남깁니다.

```mermaid
sequenceDiagram
    autonumber
    participant C as 프로그램 (C#)
    participant A as API 서버
    participant S as 저장소 (SFTP, NAS)
    participant D as DB

    C->>A: PUT /api/files?folderPath=/images&fileName=banner.jpg<br/>본문 = 파일 내용 (토큰 포함)
    A->>A: 토큰으로 누구인지, 접속 IP, 서버 시각 확인
    A->>S: 받는 대로 임시 이름으로 저장 → 다 받으면 진짜 이름으로
    A->>D: 파일 목록 갱신 (크기, 올린 사람)
    A->>D: 기록: 누가·언제·무엇을·어디에·어떻게
    A-->>C: 남긴 기록
```

| 작업 | 주소 | 서버가 하는 일 |
|---|---|---|
| 올리기 | `PUT /api/files` | 저장소에 저장 → 목록(DB) 갱신 → 기록 (새로 올림 / 덮어씀) |
| 내려받기 | `POST /api/downloads` → (S3) 저장소에서 바로 / (SFTP) `GET /api/files/content` | 목록에 있는지 확인 → (S3) 기록 후 5분짜리 주소, (SFTP) 저장소에서 읽어서 보낸 뒤 기록 (내려받음) |
| 삭제 | `DELETE /api/files` | 목록에 있는지 확인 → 누가 지우는지 먼저 적음 → 저장소에서 지움 → 목록에서 빼고 기록 (삭제). 끊기면 1분마다 도는 작업이 마무리 |

- 파일은 메모리에 쌓지 않고 **받는 대로 흘려보냅니다.** 큰 파일도 괜찮습니다.
- 올리다 끊기면 임시 파일만 지워서 **기존 파일은 그대로**입니다.
- 저장소 작업이 실패하면 목록과 기록은 바뀌지 않고, 실패는 서버 로그에 남습니다. (응답 502)
- SFTP 접속은 매번 새로 열지 않고 **접속 보관함(커넥션 풀)**에서 돌려 씁니다. 동시에 쓰는 접속은 `app.sftp.pool-size`(기본 5)개까지이고, 모두 쓰는 중이면 `borrow-timeout`(기본 60초)만큼 기다렸다가 그래도 안 되면 "잠시 후 다시"(503)를 돌려줍니다.
- 서버는 **SFTP 서버의 지문(host key fingerprint)을 확인**하고 접속합니다. 설정한 지문과 다른 서버에는 비밀번호도 파일도 보내지 않습니다.
- 파일 이름과 폴더에 `..` 같은 값은 받지 않아서, 정해진 폴더 밖으로 파일을 쓸 수 없습니다.

### 기록을 믿을 수 있게 하는 규칙

| 규칙 | 이유 |
|---|---|
| "누가"는 토큰에서, "어디서(IP)"는 접속 정보에서 **서버가 직접** 꺼냄 | 클라이언트가 보낸 이름을 믿으면 다른 사람인 척할 수 있음 |
| "언제"는 **서버 시각** | 사용자 PC 시계는 틀리거나 바꿀 수 있음 |
| 기록은 **서버가 작업을 끝낸 뒤에** 남김 | 클라이언트가 "했어요"라고 말하는 것만으로는 기록되지 않음 |
| 한 번 남긴 기록은 바꾸지 않음 | 기록을 나중에 고치는 조작 방지 |

### 기록 검색

`GET /api/records` 로 폴더·파일 이름·기간 조건을 섞어서 최근 것부터 찾습니다. **기간은 꼭 있어야 하고 최대 한 달(31일)** 입니다.
파일 하나의 이력(`GET /api/records/file`)만 기간 없이 전체를 봅니다. 자세한 내용: [docs/기록 검색 방식.md](docs/기록%20검색%20방식.md)

- **일반 사용자는 자기 기록만 봅니다.** 서버가 토큰의 아이디로만 찾으므로, 다른 사람 아이디를 보내도 무시됩니다.
- 모든 사람의 기록은 관리자가 관리자 페이지(`GET /api/admin/records`)에서 봅니다. 사람과 작업 종류로도 거를 수 있습니다.

- 폴더 조건은 하위 폴더까지 포함합니다. (`/images` → `/images/banner` 도 나옴)
- **시각은 언제나 UTC** 로 저장하고 주고받습니다. 기간(`from` 이상, `to` 미만)도 UTC 시각(`2026-11-30T15:00:00Z`)으로 받고, 날짜를 시각으로 바꾸는 일은 화면(프로그램·관리자 페이지)이 자기 시간대로 합니다. 보여줄 때도 화면이 자기 시간대로 바꿉니다.
- 기록이 쌓여도 느려지지 않게, 파일 목록과 같은 **키셋 페이징**(`beforeTime` + `beforeId`)을 씁니다. ([4장](#4-동작-원리--천만-건을-느리지-않게-보여주기))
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
        DB[("DB<br/>기록<br/>파일 목록<br/>사용자 계정")]
    end

    Storage[("SFTP (NAS)<br/>실제 파일")]
    CDN["CDN"]

    Client -- "로그인, 폴더·파일 목록, 기록, 파일 내용<br/>(HTTP)" --> API
    API --> DB
    API -- "저장·읽기·삭제 (열쇠는 서버만 가짐)" --> Storage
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
| DB | PostgreSQL 17 (개발·테스트: 도커 `ftpupdater-postgres`, 운영: 같은 버전) · 표는 **Flyway** SQL 로만 만들고 바꿈 · 기록 표는 월 단위 파티션 |
| 파일 저장소 | SFTP (Apache MINA SSHD) |
| 테스트 | JUnit 5 · MockMvc · ArchUnit (구조 규칙 검사) · 가짜 SFTP 서버 (Apache MINA SSHD) |

---

## 3. 동작 원리 ① 로그인과 토큰

로그인 방식은 **토큰(JWT)**입니다. 서버는 "누가 로그인했는지"를 따로 기억하지 않고(세션 없음), 로그인할 때 **서명된 출입증(토큰)**을 줍니다. 이후 요청마다 프로그램이 그 토큰을 보여주는 방식입니다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant C as 프로그램 (C#)
    participant I as IdP (로그인 서버)
    participant A as API 서버 (Spring)
    participant D as DB

    U->>C: [로그인] 누르기
    C->>I: 브라우저로 로그인 페이지 열기
    U->>I: 본인 확인 (비밀번호·인증번호는 여기에만)
    I-->>C: 일회용 교환권
    C->>A: POST /api/auth/idp-login (교환권)
    A->>I: 교환권을 내고 누구인지 확인
    A->>D: IdP 고유번호로 사용자 찾기 (처음이면 등록)
    A->>A: JWT 토큰 만들기 (8시간 유효, 비밀키로 서명)
    A-->>C: { accessToken, expiresAt, displayName }
    C->>C: 토큰을 메모리에 보관 (파일에 저장하지 않음)

    Note over C,A: 이후 모든 요청
    C->>A: GET /api/... <br/>Authorization: Bearer 토큰
    A->>A: 서명과 만료 시간 확인
    A-->>C: 결과 (토큰이 틀리면 401)
```

관리자 페이지는 아직 아이디·비밀번호(`POST /api/auth/login`)로 로그인합니다. 자세한 내용: [docs/로그인 방식.md](docs/로그인%20방식.md)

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
2. 폴더는 **펼칠 때 200개씩** 불러옵니다.
3. 파일은 **스크롤할 때 200개씩** 불러옵니다.

### 목록은 저장소가 아니라 DB에서

저장소에 폴더 목록을 물으면 SFTP 는 그 폴더의 파일을 **한꺼번에 전부** 보내 줍니다. 5만 개 폴더를 열 때마다 5만 개를 받아야 하고, 이름 검색도 안 됩니다.
그래서 저장소에 있는 파일 목록을 서버 DB(`stored_file`, `stored_folder` 테이블)에 두고, 화면은 DB에서 읽습니다.

| 언제 | DB 목록이 바뀌는 방법 |
|---|---|
| 이 프로그램으로 올리기 | 저장이 끝나는 순간 서버가 바로 반영 (**올린 사람**도 함께) |
| 이 프로그램으로 삭제 | 저장소에서 지운 뒤 서버가 바로 목록에서 뺌 |

**주의:** 이 프로그램을 거치지 않은 변경(파일질라 등으로 NAS 를 직접 바꿈)은 목록에 반영되지 않습니다.
또 처음 운영을 시작할 때 저장소에 이미 있던 파일을 목록에 넣는 **초기 가져오기**가 따로 필요합니다. (아직 없음)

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
    upload["⬆️ upload (올리기)<br/>바로 올리기, 서버를 거쳐 올리기"]
    download["⬇️ download (내려받기)<br/>바로 받기, 서버를 거쳐 받기"]
    scan["🔍 scan (저장소 점검)<br/>폴더 갱신, 가져오기, 주 1회 대사"]
    file["📁 file (파일)<br/>목록·옮기기·삭제, 저장소 접속"]
    record["📝 record (기록)<br/>누가·언제·무엇을 기록, 검색"]
    permission["🔑 permission (폴더 권한)<br/>이 폴더를 써도 되는지 확인"]
    event["📣 event (이벤트)<br/>파일이 바뀌면 다른 시스템에 알리기"]
    common["🧰 common (공통)<br/>오류 응답, 요청 로그"]

    auth -- "UserAuthentication<br/>(공개 인터페이스만)" --> user
    auth --> common
    upload -- "FileRecorder<br/>(기록 남기기)" --> record
    upload -- "FileCatalog, 저장소 포트" --> file
    download -- "FileRecorder" --> record
    download -- "FileCatalog, 저장소 포트" --> file
    file -- "FileRecorder" --> record
    event -- "FileRecordListener<br/>(기록이 남으면 알림을 받음)" --> record
    event --> file
    event --> common
    upload --> common
    scan -- "FileCatalogForScan,<br/>저장소 훑어보기" --> file
    upload --> permission
    download --> permission
    scan --> permission
    file -- "FolderAccess<br/>(권한 확인)" --> permission
    permission --> common
    download --> common
    scan --> common
    file --> common
    record --> common
```

- `auth` 는 `user` 의 DB 테이블이나 내부 클래스를 **모릅니다.** `user` 가 공개한 `UserAuthentication` 인터페이스만 씁니다.
- `upload`, `download`, `scan` 은 서로 모릅니다. 처리 방식이 거의 달라서, 한쪽을 고쳐도 다른 쪽에 영향이 없게 나눴습니다.
- `upload`, `download`, `file` 은 `record` 가 공개한 `FileRecorder` 로만 기록을 남깁니다. `record` 는 파일을 어떻게 올리고 받는지 모릅니다. "누가"는 Spring Security 가 검증한 토큰에서 바로 꺼냅니다.
- 파일을 다루는 기능은 모두 맨 먼저 `permission` 의 `FolderAccess` 로 폴더 권한을 확인합니다.
- 저장소에서 지우기·옮기기는 `file` 이 밖에 공개하지 않습니다. 다른 모듈이 기록 없이 파일을 지울 수 없습니다.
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
| 운영 서버 | — | 환경변수로 넣음 (`JWT_SECRET`, `INIT_ADMIN_PASSWORD`, `DB_URL`, `SFTP_PASSWORD` …) |

배포용 jar 파일을 만들 때도 `application-local.yaml` 은 빠지도록 `build.gradle` 에 설정해 두었습니다.

---

## 7. 실행 방법

### 준비물

- Java 21
- Docker (개발용 DB, 저장소, FTP)
- Windows + .NET 10 SDK (프로그램 화면 수정은 Visual Studio Community 권장)

### ⓪ 개발에 필요한 도커 (DB, 저장소, FTP)

`dev/docker-compose.yml` 하나에 다 들어 있습니다. 이 프로젝트만 쓰는 컨테이너이고, 내 PC(127.0.0.1)에서만 접속됩니다.

| 컨테이너 | 주소 | 무엇 |
|---|---|---|
| `ftpupdater-postgres` | `127.0.0.1:5441` | PostgreSQL 17. 개발 DB `ftpupdater`, 테스트 DB `ftpupdater_test` |
| `ftpupdater-seaweedfs` | `127.0.0.1:8334` | S3 저장소 (SeaweedFS). 버킷 `ftpupdater`, `ftpupdater-test` |
| `ftpupdater-ftp` | `127.0.0.1:2121` | 업체 FTP 흉내 (SFTPGo). 받은 파일을 위의 저장소에 넣어 줌 |

```bash
# 처음 한 번: 견본을 복사해서 <...> 를 채웁니다 (둘 다 Git 제외)
cp dev/.env.example dev/.env
cp dev/ftp/ftp-users.json.example dev/ftp/ftp-users.json

# 켜기 / 끄기
docker compose -f dev/docker-compose.yml up -d
docker compose -f dev/docker-compose.yml stop

# DB 들여다보기
docker exec -it ftpupdater-postgres psql -U postgres -d ftpupdater
```

- 계정, DB, 버킷은 처음 켤 때 저절로 만들어집니다. (`dev/postgres/init.sql`, `seaweedfs-buckets`)
- `ftpupdater-seaweedfs-buckets` 는 버킷을 만들고 바로 끝나는 컨테이너라 `Exited (0)` 이 정상입니다.
- 비밀번호와 키는 `dev/.env`, `dev/ftp/ftp-users.json`, `application-local.yaml` 에 같은 값으로 적습니다.
- `down -v` 는 DB 와 저장소의 내용까지 지웁니다.

표는 API 서버가 켜질 때 **Flyway** 가 `api/src/main/resources/db/migration/` 의 SQL 파일을 순서대로 적용해서 만듭니다.
JPA 는 표를 만들지 않고 엔티티와 맞는지 확인만 합니다. (`ddl-auto: validate`)
기록 표(`file_record`)는 달마다 나뉘어 있고(파티션), 서버가 켜질 때와 매일 18:00 UTC 에 앞으로 3달 치 파티션을 미리 만듭니다. (달 경계도 UTC)

### ⓪-2 S3 저장소 (SeaweedFS, 도커) — `app.storage.type: s3` 일 때만

위의 `ftpupdater-seaweedfs` 를 씁니다. 저장소 점검 테스트(StorageScanApiTests)의 버킷 `ftpupdater-scan-test` 는 테스트가 스스로 만들고 비웁니다.

`application-local.yaml` 의 `app.s3.endpoint` 는 `http://127.0.0.1:8334` 으로 적습니다. `localhost` 로 적으면 데스크톱 프로그램이 IPv6 로 먼저 접속하다가 파일마다 21초를 기다립니다. (`docs/설계-결정-기록.md` T7)

`application-local.yaml` 에 S3 키가 없으면 S3 테스트는 건너뜁니다. 저장소를 바꾸면(sftp ↔ s3) 목록(DB)에는 있지만 그 저장소에는 없는 파일이 생길 수 있습니다.
저장소에 이미 파일이 있으면 관리자 페이지의 **[저장소 점검 → 초기 가져오기 시작]** 으로 목록에 넣습니다. 저장소와 목록이 어긋난 곳은 주 1회 대사가 찾아서 같은 화면에 보여줍니다.

### ① API 서버

```bash
cd api

# 1) 내 PC 전용 설정 파일 만들기 (처음 한 번)
cp src/main/resources/application-local.yaml.example src/main/resources/application-local.yaml
#    → 파일을 열어 JWT 비밀키, 관리자 비밀번호, 저장소(SFTP) 접속 정보를 채웁니다.
#      비밀키 만들기 (PowerShell):
#      [Convert]::ToBase64String((1..48 | % { Get-Random -Max 256 }))

# 2) 서버 실행 (http://localhost:18090)
./gradlew bootRun

# 테스트 (모듈 규칙 + 헥사고날 규칙 + 로그인 API + 파일 API(올리기·목록·내려받기·삭제·옮기기·기록) + SFTP + 기록 파티션 + 폴더 권한 + 이벤트 + IdP 로그인, 109개)
#   도커 DB 가 켜져 있어야 합니다. 테스트 DB 를 비우고 Flyway 로 다시 만든 뒤 검사합니다.
#   가짜 SFTP 서버를 직접 띄워서 실제 저장까지 확인합니다.
./gradlew test
```

처음 실행하면 설정 파일에 적은 비밀번호로 관리자 계정(`admin`)이 자동으로 만들어집니다.

**SFTP 서버 지문 넣기 (처음 한 번):** `host-key-fingerprint` 를 비워 둔 채 업로드를 한 번 해 보면, 서버가 접속을 거부하면서 로그에 이렇게 알려줍니다.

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

### ③ 관리자 페이지 (웹)

```bash
cd admin
npm install      # 처음 한 번 (Node.js 필요)
npm run dev      # → http://localhost:18091 (API 서버가 켜져 있어야 함. [사용자]·[사용자 그룹]·[폴더 권한]·[이벤트 알림] 화면은 ④ 관리자 서버도)
```

관리자 계정(`admin`)으로 로그인하면 누가·언제·어떤 파일을 올리고/내려받고/지웠는지 검색할 수 있습니다. 자세한 내용은 [admin/README.md](admin/README.md)

### ④ 관리자 서버 (`admin-api/`)

관리자 페이지의 **[사용자]** 화면(계정 추가·비활성화·비밀번호 초기화·관리자 정하기)과 **[사용자 그룹]**(그룹 만들기, 사람 넣기, 폴더 권한 고르기)·**[폴더 권한]** 화면(폴더와 접속을 묶은 권한 만들기), **[이벤트 알림]** 화면(파일이 바뀌면 부를 곳 정하기)이 쓰는 서버입니다.

```bash
cd admin-api
# 처음 한 번: 견본을 복사하고 api 의 application-local.yaml 과 같은 값(DB, JWT 비밀키, 이벤트 암호화 키)을 적습니다.
cp src/main/resources/application-local.yaml.example src/main/resources/application-local.yaml
./gradlew bootRun   # http://localhost:18092 (표를 만드는 api 서버를 먼저 한 번 켜 둔 DB 여야 함)
./gradlew test      # api 테스트와 동시에 돌리지 마세요 (같은 테스트 DB 를 비우고 씀)
```

자세한 내용은 [docs/관리자 서버 방식.md](docs/관리자%20서버%20방식.md)

### API 직접 호출해 보기

```bash
# 로그인 → 토큰 받기
curl -X POST http://localhost:18090/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"admin","password":"<설정한 비밀번호>"}'

# 토큰으로 내 정보 보기
curl http://localhost:18090/api/auth/me -H "Authorization: Bearer <받은 토큰>"

# 올리기 (내 PC 의 a.txt 를 서버 /test 폴더에. 트랜스코딩 접속. 저장소가 SFTP 이면 mode=NORMAL)
curl -X PUT "http://localhost:18090/api/files?folderPath=/test&fileName=a.txt&mode=TRANSCODING" \
     -H "Authorization: Bearer <받은 토큰>" \
     -H "Content-Type: application/octet-stream" --data-binary @a.txt

# 내려받기
curl "http://localhost:18090/api/files/content?folderPath=/test&fileName=a.txt" \
     -H "Authorization: Bearer <받은 토큰>" -o a-받음.txt
```

| 메서드 | 주소 | 설명 | 토큰 필요 |
|---|---|---|---|
| POST | `/api/auth/login` | 아이디·비밀번호로 로그인, 토큰 발급 (관리자 페이지) | ✗ |
| GET | `/api/auth/idp` | IdP 로그인 페이지를 열 때 필요한 값 | ✗ |
| POST | `/api/auth/idp-login` | IdP 의 교환권으로 로그인, 토큰 발급 (데스크톱) | ✗ |
| GET | `/api/auth/me` | 로그인한 사용자 정보 | ✓ |
| GET | `/api/folders?parentPath=/&afterName=&size=200` | 하위 폴더 목록 (DB, 이름순으로 나눠서, 파일 수·하위 폴더 여부 포함) | ✓ |
| GET | `/api/files?folderPath=&afterName=&size=` | 파일 목록 (DB, 이름순, 최대 500건씩, 올린 사람 포함) | ✓ |
| POST | `/api/uploads` (JSON `folderPath`, `fileName`, `fileSize`, `mode`) | 올리기 시작. 일반 접속(`NORMAL`)이고 S3 이면 `direct: true` + 허가증 주소(15분), SFTP 이거나 트랜스코딩 접속(`TRANSCODING`)이면 `direct: false` | ✓ |
| GET | `/api/upload-modes` | 내가 고를 수 있는 접속 | ✓ |
| GET | `/api/ftp-connection` | 업체 FTP 접속 정보. 트랜스코딩 권한이 있고 `app.ftp.direct-from-client` 가 켜져 있을 때만 `available: true` | ✓ |
| POST | `/api/ftp-uploads` (JSON `folderPath`, `fileName`, `fileSize`) | 앱이 업체 FTP 로 직접 올리기 시작 → 올리기 번호, FTP 폴더 | ✓ |
| POST | `/api/ftp-uploads/{uploadId}/complete` | FTP 로 다 올렸음 → 서버가 저장소에서 확인하고 목록 갱신, 기록 | ✓ |
| POST | `/api/uploads/{uploadId}/complete` | 저장소에 직접 다 올렸음 → 서버가 저장소에서 확인, 진짜 자리로 옮기고 목록 갱신, 기록 | ✓ |
| PUT | `/api/files?folderPath=&fileName=&mode=` | 올리기 (SFTP 또는 업체 FTP 로 중계). 본문 = 파일 내용 (`application/octet-stream`) → 저장, 목록 갱신, 기록 | ✓ |
| POST | `/api/downloads` (JSON `folderPath`, `fileName`) | 내려받기 시작. S3 이면 기록 후 `direct: true` + 허가증 주소(5분), SFTP 이면 `direct: false` + 크기. 목록에 없으면 404 | ✓ |
| GET | `/api/files/content?folderPath=&fileName=` | 내려받기 (SFTP 중계, 예전 프로그램). 응답 본문 = 파일 내용 → 기록 | ✓ |
| DELETE | `/api/files?folderPath=&fileName=` | 지우기 → 목록에서 빼고 기록 | ✓ |
| GET | `/api/records?from=&to=&folderPath=&fileName=&beforeTime=&beforeId=&size=` | **내 기록** 검색 (로그인한 사람 것만, 최근 것부터, 최대 100건씩). `from`·`to` 는 꼭 있어야 하고 최대 31일, UTC 시각 (예: `2026-11-30T15:00:00Z`) | ✓ |
| GET | `/api/records/file?folderPath=&fileName=&beforeTime=&beforeId=&size=` | 파일 하나에 **내가** 한 일, 전체 기간. 옮겨 나간 것도 나옴 | ✓ |
| GET | `/api/admin/records/file?...` | 파일 하나에 모두가 한 일, 전체 기간 | 관리자 |
| POST | `/api/files/move` (JSON `folderPath`, `fileName`(없으면 폴더 통째), `targetFolderPath`) | 파일·폴더 옮기기. 옮긴 파일마다 기록(MOVE) 한 줄, 같은 작업 번호 | ✓ |
| GET | `/api/admin/records?...&action=DOWNLOAD` | 관리자용 기록 검색. 작업 종류(NEW, OVERWRITE, DOWNLOAD, DELETE, MOVE)로도 거름 | 관리자 |
| POST | `/api/folders/import` (JSON `folderPath`) | 폴더 갱신 (S3 만): 저장소의 그 폴더 바로 안에서 목록에 없는 파일·하위 폴더를 넣음. 대개 바로 끝남 | ✓ |
| POST | `/api/admin/storage-scans` (JSON `kind`: `IMPORT` 또는 `RECONCILE`, `folderPath` 비우면 전체) | 저장소 점검 시작 (S3 만). 전체는 202 로 바로 돌아오고 서버가 뒤에서 조각으로 진행. 같은 범위를 하는 중이면 409 | 관리자 |
| GET | `/api/admin/storage-scans`, `/api/admin/storage-scans/{id}` | 점검 작업 진행 상황 (누가·언제·지금 보는 곳·본/넣은/찾은 개수) | 관리자 |
| GET | `/api/admin/storage-scans/{id}/mismatches?afterId=&size=` | 점검에서 찾은 어긋난 곳 (기록 없이 생김·사라짐·바뀜), 번호순 키셋 | 관리자 |
| POST | `/api/admin/event-target-tests/{id}` | 이벤트 보낼 곳에 시험용 이벤트 하나를 바로 보내 보기. 결과를 돌려줌 | 관리자 |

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
│     ├─ record/                         📝 기록 모듈 (남기기, 검색, 달 파티션)
│     │  ├─ FileRecorder.java               다른 모듈이 기록을 남기는 창구
│     │  ├─ FileRecord.java, FileAction.java  기록 한 줄, 작업 종류
│     │  ├─ application/                    FileRecorderService, FileRecordService, 포트
│     │  └─ adapter/                        FileRecordController (HTTP), DB 저장·검색·파티션
│     ├─ permission/                     🔑 폴더 권한 모듈 (확인만. 정하기는 admin-api)
│     │  └─ FolderAccess.java               파일 기능이 맨 먼저 부르는 창구
│     ├─ file/                           📁 파일 모듈 (목록, 옮기기, 삭제, 저장소 접속)
│     │  ├─ FileCatalog.java, Storage*Port.java …  다른 모듈에 공개하는 창구 (package-info.java 에 목록)
│     │  ├─ application/                    FileListService, MoveService, DeleteFileService, 포트
│     │  ├─ adapter/in/web/                 FileController (HTTP)
│     │  ├─ adapter/out/persistence/        파일·폴더 목록 DB
│     │  └─ adapter/out/sftp/, s3/          저장소 접속 (SFTP: 서버 지문 확인, S3: 허가증 주소)
│     ├─ upload/                         ⬆️ 업로드 모듈
│     │  ├─ application/                    UploadFileService, DirectUploadService 등, 포트
│     │  ├─ adapter/in/web/                 Direct...Controller (저장소로 바로), Relay...Controller (서버를 거쳐)
│     │  └─ adapter/out/ftp/                업체 FTP 로 보내기
│     ├─ download/                       ⬇️ 내려받기 모듈
│     │  ├─ application/                    DownloadFileService, 포트
│     │  └─ adapter/in/web/                 DirectDownloadController (S3 에서 바로), RelayDownloadController (서버를 거쳐)
│     ├─ scan/                           🔍 저장소 점검 모듈 (가져오기, 대사)
│     │  ├─ application/                    StorageScanService (시작·보기), StorageScanRunner (한 조각 진행), 포트
│     │  └─ adapter/                        StorageScanController, FolderImportController, 예약 작업, DB 저장
│     ├─ event/                          📣 이벤트 모듈 (파일이 바뀌면 등록된 곳의 API 부르기)
│     │  ├─ application/                    EventRegisterService (적기), EventSendService (워커), EventTestService (시험 보내기), 포트
│     │  ├─ adapter/out/persistence/        이벤트 표 읽고 쓰기, 달 파티션
│     │  └─ adapter/out/http/               HTTP 로 보내기, 인증 키 풀기
│     └─ common/                         🧰 공통 (오류 응답, 요청 로그, 요청한 사람)
│
├─ admin/                                관리자 웹 페이지 (React): 기록 조회. 지도는 admin/README.md
│
├─ admin-api/                            Java Spring Boot 관리자 서버 (api 와 같은 구조: auth, user, permission, event, common)
│
├─ client/FtpUpdater.Client/FtpUpdater.Client/   C# 데스크톱 프로그램
│  ├─ Program.cs                         시작점: 로그인 창 → 메인 화면
│  ├─ LoginForm.cs / .Designer.cs        로그인 창 (동작 / 모양)
│  ├─ Form1.cs / .Designer.cs            메인 화면 (동작 / 모양): 폴더·파일 목록, 올리기·내려받기·옮기기·삭제 (삭제는 오른쪽 클릭 메뉴에만)
│  ├─ Resources/                          버튼 그림 (PNG). 바꾸려면 같은 이름으로 덮어쓰기
│  ├─ UploadHistoryForm.cs / .Designer.cs  기록 검색 창
│  ├─ Services/ApiClient.cs              서버 호출은 전부 여기
│  ├─ Services/FileIcons.cs              트리와 목록의 폴더·파일 아이콘 (Windows 아이콘)
│  ├─ Services/BrowserLogin.cs           브라우저로 IdP 로그인·로그아웃
│  └─ Models/                            FolderItem, FileItem
│
├─ docs/                                 설계 자료 (아키텍처 그림, 설계 결정, 전송 방식, 대용량 대비)
│  └─ images/                            README 스크린샷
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
- [x] **기록** (올리기·내려받기·삭제마다 누가·언제·무엇을·어디에·어떻게, 덮어씀 판단) — 이 프로그램의 핵심
- [x] 기록 조회 화면 (사람별·폴더별·파일 이름·기간 검색, 자세히 보기)
- [x] **실제 파일 전송** — 올리기·내려받기·삭제 모두 API 서버 → SFTP
- [x] **S3 직접 올리기** (허가증 주소, 파일 내용이 API 를 지나가지 않음) — [docs/아키텍처-2단계.md](docs/아키텍처-2단계.md)
- [x] **업체 FTP 로 올리기** (트랜스코딩용, 내려받기는 S3 주소) — [docs/FTP 올리기 방식.md](docs/FTP%20올리기%20방식.md)
- [x] **트랜스코딩 파일을 앱이 업체 FTP 로 직접 올리기** (NCP 트래픽 요금, 속도) — [docs/FTP 직접 올리기 방식.md](docs/FTP%20직접%20올리기%20방식.md)
- [x] **S3 직접 내려받기** (허가증 주소, 주소를 내줄 때 기록) — [docs/내려받기 방식.md](docs/내려받기%20방식.md)
- [x] 올리기·내려받기 진행 표시 (준비 · 보내기/받기 % · 마무리, 단계별 걸린 시간 로그)
- [ ] 5GB 넘는 파일 옮기기 (조각 복사) — [docs/대용량-준비.md](docs/대용량-준비.md) 5장
- [ ] 5GB 넘는 파일 조각 올리기, 저장소 이름을 UUID 로
- [x] **폴더/파일 목록** (서버 DB, 키셋 페이징, 올린 사람 표시)
- [x] **저장소 점검** (S3): 처음 운영할 때 이미 있던 파일을 목록에 넣는 초기 가져오기 + 주 1회 대사(기록 없이 생김·사라짐·바뀜 알리기), 관리자 페이지 화면, 데스크톱 [폴더 갱신]
- [ ] 파일 하나의 변경 이력 보기 (같은 파일의 이전 버전들)
- [x] 관리자 서버 `admin-api/` — [docs/관리자 서버 방식.md](docs/관리자%20서버%20방식.md)
- [x] **계정 관리** (추가·비활성화·비밀번호 초기화, 받은 토큰 바로 막기, 변경 기록) — [docs/계정 관리 방식.md](docs/계정%20관리%20방식.md)
- [ ] **IdP 로 로그인** (API 서버와 데스크톱 끝, 관리자 페이지가 남음) — [docs/로그인 방식.md](docs/로그인%20방식.md)
- [x] **접속 고르기** (일반: S3 바로 / 트랜스코딩: 업체 FTP) — [docs/접속 고르기 방식.md](docs/접속%20고르기%20방식.md)
- [x] **그룹과 폴더별 권한** (허용한 폴더만, 변경 기록, 관리자 정하기) — [docs/폴더 권한 방식.md](docs/폴더%20권한%20방식.md)
- [x] **이벤트** (파일이 바뀌면 등록한 곳의 API 부르기, 다시 보내기, 관리자 화면) — [docs/이벤트 보내기 방식.md](docs/이벤트%20보내기%20방식.md), [docs/이벤트 관리 화면 방식.md](docs/이벤트%20관리%20화면%20방식.md)
- [x] 개발 DB를 운영과 같은 PostgreSQL 17 로 (도커)
- [ ] 운영 DB 연결
- [ ] 대용량(표마다 1억 줄) 대비 — [docs/대용량-준비.md](docs/대용량-준비.md)
- [ ] 운영 저장소 정하고 연결
