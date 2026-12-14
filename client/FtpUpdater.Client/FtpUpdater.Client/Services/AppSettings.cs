using System.Text.Json;

namespace FtpUpdater.Client.Services;

/// <summary>
/// 프로그램 설정 (exe 옆의 appsettings.json).
/// API 서버 주소를 바꾸고 싶으면 다시 빌드하지 않고 이 파일만 고치면 됩니다.
/// </summary>
public class AppSettings
{
    public string ApiBaseUrl { get; set; } = "http://localhost:18090";

    public static AppSettings Load()
    {
        string path = Path.Combine(AppContext.BaseDirectory, "appsettings.json");
        if (!File.Exists(path)) return new AppSettings();

        var options = new JsonSerializerOptions { PropertyNameCaseInsensitive = true };
        return JsonSerializer.Deserialize<AppSettings>(File.ReadAllText(path), options) ?? new AppSettings();
    }
}
