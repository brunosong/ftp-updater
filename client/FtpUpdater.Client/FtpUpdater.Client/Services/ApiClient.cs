using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;

namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// Java API 서버와 통신하는 클래스. 서버 호출은 전부 여기에 모읍니다.
    ///
    /// 로그인에 성공하면 토큰을 들고 있다가, 이후 모든 요청에 자동으로 붙입니다.
    /// (토큰은 메모리에만 있어서 프로그램을 끄면 사라집니다)
    ///
    /// 서버 호출이 실패하면 항상 ApiException 을 던집니다. Message 는 화면에 그대로 보여주면 됩니다.
    /// </summary>
    public class ApiClient
    {
        private readonly HttpClient _http;

        public ApiClient(string baseUrl)
        {
            _http = new HttpClient();
            _http.BaseAddress = new Uri(baseUrl);
            _http.Timeout = TimeSpan.FromSeconds(15);

            // 모든 요청에 프로그램 버전을 붙입니다. 서버가 업로드 기록에 "어떤 버전으로 올렸는지" 남깁니다.
            _http.DefaultRequestHeaders.Add("X-Client-Version", GetProgramVersion());
        }

        /// <summary>서버 주소 (화면에 보여주는 용도)</summary>
        public string BaseUrl
        {
            get { return _http.BaseAddress!.ToString(); }
        }

        /// <summary>로그인한 사용자 정보. 로그인 전이면 null.</summary>
        public LoginResponse? CurrentUser { get; private set; }

        // ═════════════════════════ 로그인 ═════════════════════════

        /// <summary>로그인. 성공하면 토큰을 저장하고, 이후 요청에 자동으로 붙입니다.</summary>
        public async Task<LoginResponse> LoginAsync(string username, string password)
        {
            var request = new LoginRequest();
            request.Username = username;
            request.Password = password;

            HttpResponseMessage response = await PostAsync("/api/auth/login", request);
            LoginResponse login = await ReadBodyAsync<LoginResponse>(response);

            CurrentUser = login;
            _http.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", login.AccessToken);
            return login;
        }

        /// <summary>로그아웃: 들고 있던 토큰을 버립니다.</summary>
        public void Logout()
        {
            CurrentUser = null;
            _http.DefaultRequestHeaders.Authorization = null;
        }

        // ═════════════════════════ 업로드 기록 ═════════════════════════

        /// <summary>
        /// 업로드 시작을 서버에 알립니다. 서버가 기록을 만들고 기록 번호(Id)를 돌려줍니다.
        /// "누가", "언제", "어디서(IP)"는 서버가 직접 정하므로 보내지 않습니다.
        /// </summary>
        public async Task<UploadRecord> StartUploadAsync(string fileName, long fileSize, string fileHash, string folderPath)
        {
            var request = new StartUploadRequest();
            request.FileName = fileName;
            request.FileSize = fileSize;
            request.FileHash = fileHash;
            request.FolderPath = folderPath;

            HttpResponseMessage response = await PostAsync("/api/uploads", request);
            return await ReadBodyAsync<UploadRecord>(response);
        }

        /// <summary>업로드 성공을 서버에 알립니다.</summary>
        public async Task<UploadRecord> CompleteUploadAsync(long uploadId)
        {
            HttpResponseMessage response = await PostAsync("/api/uploads/" + uploadId + "/complete", null);
            return await ReadBodyAsync<UploadRecord>(response);
        }

        /// <summary>
        /// 업로드 기록을 검색합니다. 최근 것부터 돌려줍니다.
        /// 빈 칸("")이나 null 인 조건은 쓰지 않습니다.
        /// 다음 페이지를 볼 때는 지난 결과의 마지막 Id 를 beforeId 로 넘깁니다.
        /// </summary>
        public async Task<List<UploadRecord>> SearchUploadsAsync(UploadSearchOptions options)
        {
            // 주소 뒤에 붙일 검색 조건 만들기: ?username=hong&from=2026-12-01 ...
            var query = new List<string>();
            AddQuery(query, "username", options.Username);
            AddQuery(query, "folderPath", options.FolderPath);
            AddQuery(query, "fileName", options.FileName);
            if (options.From != null)
            {
                AddQuery(query, "from", options.From.Value.ToString("yyyy-MM-dd"));
            }
            if (options.To != null)
            {
                AddQuery(query, "to", options.To.Value.ToString("yyyy-MM-dd"));
            }
            if (options.BeforeId != null)
            {
                AddQuery(query, "beforeId", options.BeforeId.Value.ToString());
            }
            AddQuery(query, "size", options.Size.ToString());

            string url = "/api/uploads?" + string.Join("&", query);
            HttpResponseMessage response = await GetAsync(url);
            return await ReadBodyAsync<List<UploadRecord>>(response);
        }

        private static void AddQuery(List<string> query, string name, string? value)
        {
            if (string.IsNullOrWhiteSpace(value))
            {
                return;
            }
            query.Add(name + "=" + Uri.EscapeDataString(value.Trim()));
        }

        // ═════════════════════════ 공통: 보내기 / 받기 ═════════════════════════

        /// <summary>POST 요청. body 를 JSON 으로 보냅니다. 실패 응답이면 ApiException.</summary>
        private async Task<HttpResponseMessage> PostAsync(string url, object? body)
        {
            HttpResponseMessage response;
            try
            {
                response = await _http.PostAsJsonAsync(url, body);
            }
            catch (HttpRequestException)
            {
                throw new ApiException("서버에 연결할 수 없습니다.\n(" + BaseUrl + ")");
            }
            catch (TaskCanceledException)
            {
                throw new ApiException("서버 응답이 너무 늦습니다.\n(" + BaseUrl + ")");
            }

            await ThrowIfFailedAsync(response);
            return response;
        }

        /// <summary>GET 요청. 실패 응답이면 ApiException.</summary>
        private async Task<HttpResponseMessage> GetAsync(string url)
        {
            HttpResponseMessage response;
            try
            {
                response = await _http.GetAsync(url);
            }
            catch (HttpRequestException)
            {
                throw new ApiException("서버에 연결할 수 없습니다.\n(" + BaseUrl + ")");
            }
            catch (TaskCanceledException)
            {
                throw new ApiException("서버 응답이 너무 늦습니다.\n(" + BaseUrl + ")");
            }

            await ThrowIfFailedAsync(response);
            return response;
        }

        /// <summary>성공 응답의 JSON 을 원하는 모양(T)으로 읽습니다.</summary>
        private static async Task<T> ReadBodyAsync<T>(HttpResponseMessage response)
        {
            T? body = await response.Content.ReadFromJsonAsync<T>();
            if (body == null)
            {
                throw new ApiException("서버 응답을 읽을 수 없습니다.");
            }
            return body;
        }

        /// <summary>
        /// 실패 응답(400, 401, 500 등)이면 서버가 보낸 오류 메시지로 ApiException 을 던집니다.
        /// 서버는 오류를 { "code": "...", "message": "..." } 모양으로 보냅니다.
        /// </summary>
        private static async Task ThrowIfFailedAsync(HttpResponseMessage response)
        {
            if (response.IsSuccessStatusCode)
            {
                return;
            }

            try
            {
                ApiError? error = await response.Content.ReadFromJsonAsync<ApiError>();
                if (error != null && !string.IsNullOrWhiteSpace(error.Message))
                {
                    throw new ApiException(error.Message);
                }
            }
            catch (System.Text.Json.JsonException)
            {
                // 오류 응답이 위 모양의 JSON 이 아니면 아래 기본 메시지를 씁니다.
            }
            catch (NotSupportedException)
            {
                // 오류 응답이 JSON 이 아니면(예: HTML) 아래 기본 메시지를 씁니다.
            }

            if (response.StatusCode == HttpStatusCode.Unauthorized)
            {
                throw new ApiException("인증에 실패했습니다. 다시 로그인하세요.");
            }
            throw new ApiException("서버 오류가 발생했습니다. (" + (int)response.StatusCode + ")");
        }

        /// <summary>프로그램 버전 (예: 1.0.0). .csproj 의 Version 값입니다.</summary>
        private static string GetProgramVersion()
        {
            string version = Application.ProductVersion;

            // "1.0.0+abc123" 처럼 뒤에 빌드 정보가 붙어 있으면 앞부분만 씁니다.
            int plusIndex = version.IndexOf('+');
            if (plusIndex >= 0)
            {
                version = version.Substring(0, plusIndex);
            }
            return version;
        }
    }

    // ───────── 서버와 주고받는 데이터 모양 (Java 쪽과 이름을 맞춥니다) ─────────

    /// <summary>로그인 요청 (보내는 것)</summary>
    public class LoginRequest
    {
        public string Username { get; set; } = "";
        public string Password { get; set; } = "";
    }

    /// <summary>로그인 응답 (받는 것)</summary>
    public class LoginResponse
    {
        public string AccessToken { get; set; } = "";
        public string TokenType { get; set; } = "";
        public DateTimeOffset ExpiresAt { get; set; }
        public string Username { get; set; } = "";
        public string DisplayName { get; set; } = "";
    }

    /// <summary>업로드 시작 요청 (보내는 것)</summary>
    public class StartUploadRequest
    {
        public string FileName { get; set; } = "";
        public long FileSize { get; set; }
        public string FileHash { get; set; } = "";
        public string FolderPath { get; set; } = "";
    }

    /// <summary>업로드 기록 검색 조건. 비워 둔 조건은 쓰지 않습니다.</summary>
    public class UploadSearchOptions
    {
        public string? Username { get; set; }
        public string? FolderPath { get; set; }
        public string? FileName { get; set; }
        public DateTime? From { get; set; }
        public DateTime? To { get; set; }
        public long? BeforeId { get; set; }
        public int Size { get; set; } = 100;
    }

    /// <summary>업로드 기록 한 건 (받는 것)</summary>
    public class UploadRecord
    {
        public long Id { get; set; }

        // 누가
        public string Username { get; set; } = "";
        public string DisplayName { get; set; } = "";

        // 무엇을
        public string FileName { get; set; } = "";
        public long FileSize { get; set; }
        public string FileHash { get; set; } = "";

        // 어디에
        public string FolderPath { get; set; } = "";

        // 어떻게: Action 은 "NEW"(새로 올림) 또는 "OVERWRITE"(덮어씀)
        public string Action { get; set; } = "";
        public string? ClientIp { get; set; }
        public string? ClientVersion { get; set; }

        // 언제
        public DateTimeOffset StartedAt { get; set; }
        public DateTimeOffset? FinishedAt { get; set; }

        // 결과: Status 는 "UPLOADING"(업로드 중), "COMPLETED"(완료), "FAILED"(실패)
        public string Status { get; set; } = "";
        public string? FailReason { get; set; }
    }

    /// <summary>서버의 오류 응답</summary>
    public class ApiError
    {
        public string Code { get; set; } = "";
        public string Message { get; set; } = "";
    }

    /// <summary>서버 호출이 실패했을 때 던지는 예외. Message 는 사용자에게 보여줄 문장입니다.</summary>
    public class ApiException : Exception
    {
        public ApiException(string message) : base(message)
        {
        }
    }
}
