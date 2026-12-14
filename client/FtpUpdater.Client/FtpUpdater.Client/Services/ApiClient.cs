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
    /// </summary>
    public class ApiClient
    {
        private readonly HttpClient _http;

        public ApiClient(string baseUrl)
        {
            _http = new HttpClient();
            _http.BaseAddress = new Uri(baseUrl);
            _http.Timeout = TimeSpan.FromSeconds(15);
        }

        /// <summary>서버 주소 (화면에 보여주는 용도)</summary>
        public string BaseUrl
        {
            get { return _http.BaseAddress!.ToString(); }
        }

        /// <summary>로그인한 사용자 정보. 로그인 전이면 null.</summary>
        public LoginResponse? CurrentUser { get; private set; }

        /// <summary>
        /// 로그인. 실패하면 ApiException 을 던집니다.
        /// ApiException 의 Message 는 화면에 그대로 보여주면 됩니다.
        /// </summary>
        public async Task<LoginResponse> LoginAsync(string username, string password)
        {
            var request = new LoginRequest();
            request.Username = username;
            request.Password = password;

            // 1) 서버에 보내기
            HttpResponseMessage response;
            try
            {
                response = await _http.PostAsJsonAsync("/api/auth/login", request);
            }
            catch (HttpRequestException)
            {
                throw new ApiException("서버에 연결할 수 없습니다.\n(" + BaseUrl + ")");
            }
            catch (TaskCanceledException)
            {
                throw new ApiException("서버 응답이 너무 늦습니다.\n(" + BaseUrl + ")");
            }

            // 2) 실패 응답이면 서버가 보낸 오류 메시지를 꺼내서 알려주기
            if (!response.IsSuccessStatusCode)
            {
                string message = await ReadErrorMessageAsync(response);
                throw new ApiException(message);
            }

            // 3) 성공이면 토큰을 저장하고, 이후 요청에 자동으로 붙이기
            LoginResponse? login = await response.Content.ReadFromJsonAsync<LoginResponse>();
            if (login == null)
            {
                throw new ApiException("서버 응답을 읽을 수 없습니다.");
            }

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

        /// <summary>
        /// 서버의 오류 응답에서 사용자에게 보여줄 메시지를 꺼냅니다.
        /// 서버는 오류를 { "code": "...", "message": "..." } 모양으로 보냅니다.
        /// </summary>
        private static async Task<string> ReadErrorMessageAsync(HttpResponseMessage response)
        {
            try
            {
                ApiError? error = await response.Content.ReadFromJsonAsync<ApiError>();
                if (error != null && !string.IsNullOrWhiteSpace(error.Message))
                {
                    return error.Message;
                }
            }
            catch (Exception)
            {
                // 오류 응답이 위 모양이 아니면 아래 기본 메시지를 씁니다.
            }

            if (response.StatusCode == HttpStatusCode.Unauthorized)
            {
                return "인증에 실패했습니다. 다시 로그인하세요.";
            }
            return "서버 오류가 발생했습니다. (" + (int)response.StatusCode + ")";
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
