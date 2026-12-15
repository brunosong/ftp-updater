using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using FtpUpdater.Client.Models;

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
        // 서버 응답을 기다리는 최대 시간
        private static readonly TimeSpan NormalTimeout = TimeSpan.FromSeconds(15);  // 보통 요청
        private static readonly TimeSpan FileSendTimeout = TimeSpan.FromHours(1);   // 파일 보내기 (큰 동영상도 끝나게)
        private static readonly TimeSpan SyncTimeout = TimeSpan.FromHours(3);       // 저장소 동기화 (저장소 전체를 훑음)

        private readonly HttpClient _http;

        public ApiClient(string baseUrl)
        {
            _http = new HttpClient();
            _http.BaseAddress = new Uri(baseUrl);
            _http.Timeout = Timeout.InfiniteTimeSpan; // 요청마다 위의 시간을 따로 정합니다 (SendAsync)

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

        // ═════════════════════════ 폴더·파일 목록 ═════════════════════════

        /// <summary>parentPath 바로 아래 폴더들. 맨 위 폴더들은 "/".</summary>
        public async Task<List<FolderItem>> GetChildFoldersAsync(string parentPath)
        {
            string url = "/api/folders?parentPath=" + Uri.EscapeDataString(parentPath);
            HttpResponseMessage response = await GetAsync(url);
            return await ReadBodyAsync<List<FolderItem>>(response);
        }

        /// <summary>
        /// 폴더 안의 파일을 이름순으로 size 개까지.
        /// 다음 페이지는 지난 결과의 마지막 파일 이름을 afterName 으로 넘깁니다. (처음이면 null)
        /// </summary>
        public async Task<List<FileItem>> GetFilesAsync(string folderPath, string? afterName, int size)
        {
            var query = new List<string>();
            AddQuery(query, "folderPath", folderPath);
            AddQuery(query, "afterName", afterName);
            AddQuery(query, "size", size.ToString());

            HttpResponseMessage response = await GetAsync("/api/files?" + string.Join("&", query));
            return await ReadBodyAsync<List<FileItem>>(response);
        }

        /// <summary>
        /// 서버가 저장소(SFTP) 전체를 훑어서 파일 목록을 맞춥니다. 파일이 많으면 오래 걸립니다.
        /// </summary>
        public async Task<SyncResult> SyncStorageAsync()
        {
            var request = new HttpRequestMessage(HttpMethod.Post, "/api/files/sync");
            HttpResponseMessage response = await SendAsync(request, SyncTimeout);
            return await ReadBodyAsync<SyncResult>(response);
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

        /// <summary>
        /// 파일 내용을 서버로 보냅니다. 서버가 SFTP 에 저장하고, 내용이 시작 때 알린 해시와 같으면 기록을 "완료"로 바꿉니다.
        /// 내 PC의 파일을 열 수 없으면 IOException 이 납니다. (서버 문제는 ApiException)
        /// </summary>
        public async Task<UploadRecord> SendFileContentAsync(long uploadId, string localPath)
        {
            using (FileStream file = File.OpenRead(localPath))
            {
                // 파일을 메모리에 다 올리지 않고, 읽는 대로 보냅니다.
                var body = new StreamContent(file);
                body.Headers.ContentType = new MediaTypeHeaderValue("application/octet-stream");

                var request = new HttpRequestMessage(HttpMethod.Put, "/api/uploads/" + uploadId + "/content");
                request.Content = body;

                HttpResponseMessage response = await SendAsync(request, FileSendTimeout);
                return await ReadBodyAsync<UploadRecord>(response);
            }
        }

        /// <summary>내 PC 쪽 문제로 파일을 못 보냈을 때, 이유와 함께 서버에 실패를 알립니다.</summary>
        public async Task<UploadRecord> FailUploadAsync(long uploadId, string reason)
        {
            var body = new FailUploadRequest();
            body.Reason = reason;

            HttpResponseMessage response = await PostAsync("/api/uploads/" + uploadId + "/fail", body);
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

        /// <summary>POST 요청. body 를 JSON 으로 보냅니다.</summary>
        private async Task<HttpResponseMessage> PostAsync(string url, object body)
        {
            var request = new HttpRequestMessage(HttpMethod.Post, url);
            request.Content = JsonContent.Create(body);
            return await SendAsync(request, NormalTimeout);
        }

        /// <summary>GET 요청.</summary>
        private async Task<HttpResponseMessage> GetAsync(string url)
        {
            var request = new HttpRequestMessage(HttpMethod.Get, url);
            return await SendAsync(request, NormalTimeout);
        }

        /// <summary>
        /// 요청을 보내고 응답을 받습니다. 모든 서버 호출이 여기를 지나갑니다.
        /// timeout 안에 응답이 없거나, 연결이 안 되거나, 실패 응답이면 ApiException.
        /// </summary>
        private async Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, TimeSpan timeout)
        {
            HttpResponseMessage response;
            using (var timer = new CancellationTokenSource(timeout))
            {
                try
                {
                    response = await _http.SendAsync(request, timer.Token);
                }
                catch (HttpRequestException)
                {
                    throw new ApiException("서버에 연결할 수 없습니다.\n(" + BaseUrl + ")");
                }
                catch (TaskCanceledException)
                {
                    throw new ApiException("서버 응답이 너무 늦습니다.\n(" + BaseUrl + ")");
                }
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

    /// <summary>저장소 동기화 결과 (받는 것)</summary>
    public class SyncResult
    {
        public int FolderCount { get; set; }
        public long FileCount { get; set; }
        public int AddedCount { get; set; }      // 목록에 새로 넣은 파일
        public int ChangedCount { get; set; }    // 이 프로그램을 거치지 않고 바뀐 파일
        public int RemovedCount { get; set; }    // 저장소에서 사라져서 목록에서 뺀 파일
        public long ElapsedMillis { get; set; }
    }

    /// <summary>업로드 실패 알림 (보내는 것)</summary>
    public class FailUploadRequest
    {
        public string Reason { get; set; } = "";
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
