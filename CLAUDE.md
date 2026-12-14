# FTP Updater 프로젝트 규칙

사용자가 오브젝트 스토리지에 파일을 올리는 업무용 프로그램.
- `client/` : C# WinForms 데스크톱 프로그램 (.NET 10)
- `api/` : Java Spring Boot API 서버 (Java 21, Spring Boot 4.2, Spring Modulith)

## 가장 중요한 규칙: 코드는 쉽게

이 프로젝트 담당자는 C#/WinForms 경험이 없다. **처음 보는 사람이 파일을 열어서 위에서 아래로 읽으면 이해할 수 있는 코드**를 쓴다. 짧고 똑똑한 코드보다 길어도 뻔한 코드가 낫다.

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
  - 모듈 = `com.ftpupdater.api` 바로 아래 패키지 (`user`, `auth`, `common`)
  - 다른 모듈은 상대 모듈의 **맨 위 패키지에 있는 공개 타입**만 쓴다.
  - 모듈 안: `domain/` (순수 자바) → `application/` (유스케이스 + `port/in`, `port/out`) → `adapter/in`, `adapter/out`
- 새 기능은 기존 모듈(`user`, `auth`)의 패키지 모양을 그대로 따라 만든다.
- 생성자 주입만 쓴다. (`@Autowired` 필드 주입 금지, Lombok 쓰지 않음)
- 모듈 밖에 공개할 필요 없는 클래스는 `public` 을 빼서 패키지 안에 숨긴다.
- 로그: 성공/실패 같은 업무 흐름은 `info`/`warn`, 디버깅용은 `debug`. 비밀번호·토큰은 로그에 남기지 않는다.

## 자주 쓰는 명령

```bash
# API 테스트 (모듈 규칙 + 헥사고날 규칙 + 로그인 API 검사)
cd api && ./gradlew test

# API 서버 실행 (포트 18090, local 프로필)
cd api && ./gradlew bootRun

# 클라이언트 빌드
dotnet build client/FtpUpdater.Client/FtpUpdater.Client.slnx
```

## 설정과 비밀값
- `api/src/main/resources/application-local.yaml` : 내 PC 전용 비밀값. **Git 제외, 절대 커밋 금지.** 견본은 `application-local.yaml.example`.
- `api/src/test/resources/application-test.yaml` : 테스트용 가짜 값 (메모리 DB).
- 운영 서버는 환경변수(`JWT_SECRET`, `INIT_ADMIN_PASSWORD`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`)를 쓴다.
- 클라이언트의 API 주소는 `client/.../appsettings.json`.
- 이 PC에서 8080, 8090 포트는 다른 프로그램이 써서 API는 18090 포트를 쓴다.
