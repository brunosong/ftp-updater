using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;

namespace FtpUpdater.Client.Services;

/// <summary>
/// Java API 서버와 통신하는 클래스. 프로그램 전체에서 하나만 만들어 같이 씁니다.
/// 로그인에 성공하면 토큰을 메모리에 들고 있다가, 이후 모든 요청에 자동으로 붙입니다.
/// </summary>
public class ApiClient : IDisposable
{
    private readonly HttpClient _http;

    public ApiClient(string baseUrl)
    {
        _http = new HttpClient
        {
            BaseAddress = new Uri(baseUrl),
            Timeout = TimeSpan.FromSeconds(15),
        };
    }

    public string BaseUrl => _http.BaseAddress!.ToString();

    /// <summary>로그인한 사용자 정보. 로그인 전이면 null.</summary>
    public LoginResponse? CurrentUser { get; private set; }

    /// <summary>
    /// 로그인. 실패하면 ApiException을 던집니다 (메시지는 화면에 그대로 보여주면 됩니다).
    /// </summary>
    public async Task<LoginResponse> LoginAsync(string username, string password)
    {
        HttpResponseMessage response;
        try
        {
            response = await _http.PostAsJsonAsync("/api/auth/login", new LoginRequest(username, password));
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException)
        {
            throw new ApiException($"서버에 연결할 수 없습니다.\n({BaseUrl})");
        }

        using (response)
        {
            if (!response.IsSuccessStatusCode)
            {
                throw new ApiException(await ReadErrorMessageAsync(response));
            }

            var login = await response.Content.ReadFromJsonAsync<LoginResponse>()
                        ?? throw new ApiException("서버 응답을 읽을 수 없습니다.");

            CurrentUser = login;
            _http.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", login.AccessToken);
            return login;
        }
    }

    /// <summary>로그아웃: 메모리에 있던 토큰을 지웁니다.</summary>
    public void Logout()
    {
        CurrentUser = null;
        _http.DefaultRequestHeaders.Authorization = null;
    }

    private static async Task<string> ReadErrorMessageAsync(HttpResponseMessage response)
    {
        try
        {
            var error = await response.Content.ReadFromJsonAsync<ApiError>();
            if (!string.IsNullOrWhiteSpace(error?.Message)) return error.Message;
        }
        catch (Exception)
        {
            // 서버가 ApiError 모양이 아닌 응답을 준 경우 → 아래 기본 메시지 사용
        }

        return response.StatusCode switch
        {
            HttpStatusCode.Unauthorized => "인증에 실패했습니다. 다시 로그인하세요.",
            HttpStatusCode.Forbidden => "권한이 없습니다.",
            _ => $"서버 오류가 발생했습니다. ({(int)response.StatusCode})",
        };
    }

    public void Dispose() => _http.Dispose();
}

// ───────── API와 주고받는 데이터 모양 (Java 쪽 DTO와 이름을 맞춥니다) ─────────

public record LoginRequest(string Username, string Password);

public record LoginResponse(
    string AccessToken,
    string TokenType,
    DateTimeOffset ExpiresAt,
    string Username,
    string DisplayName);

public record ApiError(string Code, string Message);

/// <summary>API 호출이 실패했을 때. Message는 사용자에게 보여줄 문장입니다.</summary>
public class ApiException(string message) : Exception(message);
