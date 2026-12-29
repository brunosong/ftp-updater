# FTP Updater 프로젝트 규칙

**누가·언제·무엇을·어디에·어떻게 파일을 올렸는지 기록하고 관리하는** 업무용 파일 업로드 프로그램.
(파일질라 공용 계정으로는 누가 올렸는지 알 수 없어서 만듦. 업로드 기능은 기록을 남기기 위한 수단이다.)
- 새 기능을 만들 때는 "이 작업이 기록으로 남는가?"를 먼저 생각한다. 업로드·덮어쓰기·삭제는 반드시 서버를 거치고 서버가 기록한다.
  - 예외: 파일 내용은 서버를 지나가지 않아도 된다 (S3 허가증 주소, 업체 FTP 직접 올리기). 이때도 시작과 완료는 서버를 거치고, 서버가 저장소에서 확인한 뒤 기록한다. (`docs/FTP 직접 올리기 방식.md`)
- 기록의 "누가"는 클라이언트가 보낸 값이 아니라 서버가 토큰에서 꺼낸 값을, "언제"는 서버 시각을 쓴다.

- `client/` : C# WinForms 데스크톱 프로그램 (.NET 10)
- `api/` : Java Spring Boot API 서버 (Java 21, Spring Boot 4.2, Spring Modulith)
- `admin/` : 관리자 웹 페이지 (React + Vite, JavaScript). 기록 조회. 관리자 계정만
- `admin-api/` : 관리자 서버 (Java Spring Boot, `api/` 와 같은 구조). 사용자·권한·이벤트 보낼 곳 관리. 로그인(토큰 만들기)과 Flyway 는 `api/` 만 한다. (`docs/관리자 서버 방식.md`)

## 규모 가정: 대기업에서 많은 사람이 쓴다
연습을 겸해서, **모든 기능은 대기업에서 많은 사람이 동시에 쓴다고 가정하고 만든다.**
- 데이터는 **표마다 1억 줄 이상**을 가정한다. (기록 `file_record`, 파일 목록 `stored_file`, 폴더 `stored_folder` 모두)
- "지금은 데이터가 적으니 괜찮다"는 이유로 미루거나 작게 만들지 않는다. 처음부터 그 규모에서 동작하게 설계한다.
- 그래서 지킬 것:
  - 목록·검색은 모두 나눠서 가져온다. (키셋 페이징. 전체 조회, OFFSET 금지)
  - 쿼리는 인덱스를 타게 만든다. 1억 줄을 처음부터 끝까지 훑는 쿼리를 만들지 않는다.
  - 기록 표는 **월 단위 파티션**(기록 시각 기준)을 전제로 한다. 기록 검색에는 기간 조건이 들어가게 한다.
  - 큰 작업(폴더 통째로 옮기기 등)은 한 번에 메모리에 올리지 않고 나눠서 처리한다.
  - 파일 내용은 메모리에 다 올리지 않고 흘려보낸다. (스트리밍)
  - 동시에 많은 요청이 와도 버티게 한다. (접속 보관함, 시간 제한, 바쁘면 503)
- 해야 할 일과 설정값 목록은 `docs/대용량-준비.md`. 하나 끝내면 그 문서의 표시(⬜ → ✅)도 바꾼다.
- 그래도 "코드는 쉽게" 규칙은 그대로다. 규모 때문에 생긴 코드에는 **왜 이렇게 했는지**를 주석으로 적는다.

## 가장 중요한 규칙: 코드는 쉽게

이 프로젝트 담당자는 C#/WinForms 경험이 없다. **처음 보는 사람이 파일을 열어서 위에서 아래로 읽으면 이해할 수 있는 코드**를 쓴다. 짧고 똑똑한 코드보다 길어도 뻔한 코드가 낫다.

### 시각(날짜·시간): 언제나 UTC
- **저장·계산·주고받기는 모두 UTC.** 사람에게 보여줄 때만 그 사람(화면)의 시간대로 바꾼다.
  - api: `Instant` 만 쓴다. `LocalDate`/`LocalDateTime`/`ZoneId.of("Asia/Seoul")` 처럼 시간대를 가정하지 않는다. JSON 은 `...Z`.
  - DB: `timestamp with time zone`. 접속 세션도 UTC (`hibernate.jdbc.time_zone: UTC`, `SET TIME ZONE 'UTC'`).
  - client·admin: 받은 시각은 보여줄 때 내 시간대로(`ToLocalTime()`, `new Date(...)`). 사용자가 고른 날짜는 **보내기 전에 화면 쪽에서 UTC 시각으로** 바꾼다.
  - 기간은 "시작 이상, 끝 미만" (끝 날짜 하루를 넣으려면 다음날 0시를 끝으로).
  - 예약 작업(`@Scheduled`)도 `zone = "UTC"` 로 적는다.

### 테스트: 중요한 것만
- **중요하지 않은 테스트 케이스는 작성하지 않는다.** 테스트가 많을수록 고칠 때 짐이 된다.
- 쓰는 것: 기록이 빠지거나 틀리는 경우, 권한·보안, 파일·데이터가 사라지거나 덮어써지는 경우, 규모 때문에 생긴 장치(파티션 등)가 실제로 동작하는지, 구조 규칙(Modulith·헥사고날).
- 쓰지 않는 것: 입력값 하나하나의 형식 검사, 프레임워크가 이미 해 주는 동작, 화면 문구, 단순 변환.

### 공통 (client, api 둘 다)
- 주석과 로그·오류 메시지는 **한국어**로 쓴다. 클래스마다 "이 파일이 하는 일"을 맨 위 주석으로 적는다.
- 이름은 줄이지 않고 뜻이 드러나게 짓는다. (`cnt` ✗ → `fileCount` ✓)
- 한 메서드는 한 가지 일만 한다. 길어지면 이름 붙은 작은 메서드로 나눈다.
- 중첩은 2단계까지. 조건이 깊어지면 앞에서 `return` 으로 빠져나간다.
- 람다·스트림·LINQ는 한 줄로 읽히는 간단한 경우에만 쓰고, 복잡하면 평범한 `for`/`if` 로 쓴다.
- 삼항 연산자 중첩, 한 줄에 여러 일 하기, 트릭성 코드 금지.
- 쓸 일이 생기기 전에 미리 만들어 두는 추상화(인터페이스, 제네릭, 헬퍼) 금지.
- 새 라이브러리를 추가하기 전에 꼭 필요한지 먼저 묻는다.
- 비밀값(비밀번호, 키, 토큰)은 코드나 Git에 올라가는 설정 파일에 넣지 않는다.

### client (C# WinForms)
- **화면 배치와 색·글꼴 같은 모양은 Visual Studio 디자이너(`*.Designer.cs`)에서 설정한다.** 디자이너에서 볼 수 있어야 한다.
- 화면 코드(`Form1.cs` 등)에는 "버튼을 누르면 무엇을 하는지" 같은 동작만 둔다.
- 기본 컨트롤(Button, TextBox, Label, TreeView, DataGridView, ToolStrip 등)을 기본 기능으로 쓴다.
- 다음은 쓰지 않는다: Windows API 직접 호출(`DllImport`), 리플렉션, 직접 그리기(`Paint`/`OwnerDraw`/`CellPainting`/커스텀 Renderer), 커스텀 컨트롤 상속.
- 서버 호출은 `Services/ApiClient.cs` 한곳에 모은다. 화면에서 `HttpClient` 를 직접 쓰지 않는다.
- 비동기는 `async`/`await` 만 쓴다. (`Task.Run`, 스레드, `Invoke` 직접 사용 금지)

### api (Java Spring Boot)
- 구조는 **Spring Modulith 모듈 + 모듈 안은 헥사고날**로 한다.
  - 모듈 = `com.ftpupdater.api` 바로 아래 패키지 (`user`, `auth`, `file`, `upload`, `download`, `scan`, `record`, `permission`, `event`, `common`)
  - 다른 모듈은 상대 모듈의 **맨 위 패키지에 있는 공개 타입**만 쓴다.
  - 모듈 안: `domain/` (순수 자바) → `application/` (유스케이스 + `port/in`, `port/out`) → `adapter/in`, `adapter/out`
- 새 기능은 기존 모듈(`user`, `auth`, `file`, `upload`, `download`, `scan`, `record`)의 패키지 모양을 그대로 따라 만든다.
- 기록은 `record` 모듈의 `FileRecorder` 로만 남긴다. 남긴 기록을 고치거나 지우는 기능은 만들지 않는다.
- 파일을 다루는 유스케이스는 맨 먼저 `permission` 모듈의 `FolderAccess` 로 폴더 권한을 확인한다. (컨트롤러가 아니라 유스케이스에서. 관리자도 예외 없음) 올리기는 접속(일반/트랜스코딩)까지 보는 `checkUpload` 를 쓴다.
- 저장소에서 지우기·옮기기, 목록에서 빼기는 `file` 모듈만 한다. 다른 모듈에 공개하지 않는다. (기록 없이 파일이 사라지지 않게)
- 생성자 주입만 쓴다. (`@Autowired` 필드 주입 금지, Lombok 쓰지 않음)
- 모듈 밖에 공개할 필요 없는 클래스는 `public` 을 빼서 패키지 안에 숨긴다.
- 로그: 성공/실패 같은 업무 흐름은 `info`/`warn`, 디버깅용은 `debug`. 비밀번호·토큰은 로그에 남기지 않는다.
- **표(테이블)를 만들거나 바꾸는 일은 Flyway 로만 한다.** `api/src/main/resources/db/migration/V번호__무엇을_했는지.sql`
  - 새 변경은 언제나 새 파일(V2, V3 …). 이미 적용된 파일은 절대 고치지 않는다.
  - JPA 는 모든 환경에서 `ddl-auto: validate` (표를 만들지 않고 엔티티와 맞는지 확인만). 엔티티를 바꾸면 같은 내용의 SQL 파일도 만든다.
  - 인덱스·제약·파티션도 SQL 파일에. 엔티티의 `@Table(indexes=...)` 같은 것으로 만들지 않는다.
  - 1억 줄 표에 인덱스를 더할 때는 `CREATE INDEX CONCURRENTLY` (서비스를 멈추지 않게)
  - 예외 하나: 기록 표와 보낸 이벤트 표의 **달 파티션**(`file_record_2027_01`, `event_history_2027_01` 같은)은 달마다 생겨야 해서 서버(`FileRecordPartitionManager`, `EventHistoryPartitionManager`)가 만든다. 파티션 모양(기준 칸·인덱스)을 바꾸는 일은 Flyway 로.

### admin-api (관리자 서버)
- api 의 규칙을 그대로 따른다. 패키지는 `com.ftpupdater.admin`.
- 표를 바꾸는 SQL 은 여기에 두지 않는다. `api/src/main/resources/db/migration` 에만 만든다.
- 모든 주소는 관리자 토큰만 들어올 수 있다. 데스크톱 프로그램은 이 서버를 부르지 않는다.

### admin (React 관리자 페이지)
- 담당자는 React 경험이 없다. **폴더 이름만 보고 "여기 있겠구나" 할 수 있는 구조**를 지킨다. (지도는 `admin/README.md`)
  - `src/pages/` 화면 하나 = 파일 하나, `src/components/` 화면 안의 조각, `src/api.js` 서버 호출 전부, `src/styles.css` 모양 전부
- 파일 맨 위에 "이 파일이 하는 일"을 주석으로 적는다.
- 라이브러리는 `react`, `react-dom`, `vite` 만 쓴다. 화면 이동(router), 상태 관리, CSS 프레임워크, TypeScript 는 쓰지 않는다. (필요해지면 먼저 묻기)
- 서버 호출은 `src/api.js` 에만. 화면 파일에서 `fetch` 를 직접 쓰지 않는다.
- 모양은 `styles.css` 에. `.jsx` 에 `style={{...}}` 를 쓰지 않는다.
- 서버에서 받은 글자는 `{값}` 으로만 넣는다. (`dangerouslySetInnerHTML` 금지)
- 관리자만 볼 수 있게 막는 일은 API 서버가 한다. (`/api/admin/**` 은 관리자 토큰만) 화면에서 숨기는 것만으로 막았다고 보지 않는다.

## 설계 자료: 절대 빠뜨리지 않는다
왜 이렇게 만들었고 어떻게 동작하는지가 **그때그때 문서에 남아 있어야** 한다. 나중에 누가 봐도(담당자 자신도) 문서만 읽고 따라올 수 있게 **자세하게** 쓴다. 짧게 줄인 요약만 남기지 않는다.
- `docs/아키텍처-1단계.md` : 구조·흐름 그림 (Mermaid). **기능을 더하거나 흐름이 바뀌면 같은 작업에서 그림도 고친다.** 2단계(S3)로 가면 `아키텍처-2단계.md` 를 새로 만들고 1단계 문서는 지우지 않는다.
- **주요 기능마다 동작 문서 하나**: `docs/{기능 이름} 방식.md` (예: `대사 방식.md`, `스캔 방식.md`). 기능을 만들거나 동작이 바뀌면 같은 작업에서 만들고 고친다.
  - 처음 보는 사람이 이 문서만 읽고 "버튼을 누르면 서버 안에서 무슨 일이 어떤 순서로 일어나는지" 알 수 있게 상세하게 쓴다.
  - 들어갈 것: 한 줄 요약, 언제·누가 쓰나, 전체 흐름 플로우차트(Mermaid), 단계별 자세한 흐름, 주고받는 순서(sequenceDiagram), 상태 변화(stateDiagram, 있으면), 예시(구체적인 파일·폴더로), 잘못되지 않게 하는 장치와 그 이유, 규모(1억 줄)에서 어떻게 버티나, 설정값, 관련 코드 위치(파일 경로), 테스트로 확인하는 것, 알려진 한계.
  - 아키텍처 문서는 전체 지도, 동작 문서는 기능 하나의 자세한 설명. 둘이 겹치면 아키텍처 문서는 짧게 두고 동작 문서로 연결한다.
- `docs/설계-결정-기록.md` : 중요한 결정(고른 것, 버린 대안, 이유), 타임라인, 문제 해결 기록. 결정이 바뀌면 지우지 말고 "바뀜"으로 표시하고 새로 적는다. 문제를 해결하면 증상·원인·해결·배운 것을 적는다.
- 사용자와 나눈 설계 토론에서 나온 결론(예: 왜 NAS 계정을 프로그램에 넣지 않나)도 결정 기록에 남긴다.
- 측정 결과(EXPLAIN, 부하 시험 숫자)는 지우지 말고 문서에 남긴다.
- README 의 "설계 자료" 표에 문서 목록을 유지한다.

## 커밋
- **작업 하나가 끝날 때마다 커밋한다.** (테스트·빌드가 통과한 뒤) 묻지 않고 바로 커밋하고, 커밋했다고 알려준다.
- 커밋 메시지는 한국어로. 첫 줄에 무엇을 했는지, 아래에 `-` 로 자세한 내용.
- 그 작업에서 바꾼 파일만 넣는다. Visual Studio 가 저절로 바꾼 파일(`*.Designer.cs`, `*.resx` 등)처럼 작업과 상관없는 변경은 빼고 알려준다.
- push 는 따로 요청이 있을 때만 한다.

## 자주 쓰는 명령

```bash
# API 테스트 (도커(dev/docker-compose.yml)가 켜져 있어야 함. 테스트 DB 를 비우고 Flyway 로 다시 만든 뒤 검사)
cd api && ./gradlew test

# API 서버 실행 (포트 18090, local 프로필)
cd api && ./gradlew bootRun

# 관리자 서버 테스트 (api 테스트와 같은 테스트 DB 를 비우고 쓰므로 동시에 돌리지 않기) / 실행 (포트 18092)
cd admin-api && ./gradlew test
cd admin-api && ./gradlew bootRun

# 클라이언트 빌드
dotnet build client/FtpUpdater.Client/FtpUpdater.Client.slnx

# 관리자 페이지 (처음 한 번 npm install) → http://localhost:18091
cd admin && npm run dev
cd admin && npm run build
```

## 설정과 비밀값
- `api/src/main/resources/application-local.yaml` : 내 PC 전용 비밀값. **Git 제외, 절대 커밋 금지.** 견본은 `application-local.yaml.example`.
- `api/src/test/resources/application-test.yaml` : 테스트용 가짜 값. DB 는 도커 PostgreSQL 의 테스트 전용 DB `ftpupdater_test`.
- 개발용 도커는 `dev/docker-compose.yml` 하나에 모은다: DB `ftpupdater-postgres`(5441, DB `ftpupdater`), 저장소 `ftpupdater-seaweedfs`(8334), FTP `ftpupdater-ftp`(2121). 비밀값은 `dev/.env`, `dev/ftp/ftp-users.json` (Git 제외).
- 운영 서버는 환경변수(`JWT_SECRET`, `INIT_ADMIN_PASSWORD`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, 이벤트를 쓰면 `EVENT_ALLOWED_HOSTS`, `EVENT_SECRET_KEY`)를 쓴다.
- 클라이언트의 API 주소는 `client/.../appsettings.json`.
- 이 PC에서 8080, 8090 포트는 다른 프로그램이 써서 API는 18090 포트를 쓴다.
