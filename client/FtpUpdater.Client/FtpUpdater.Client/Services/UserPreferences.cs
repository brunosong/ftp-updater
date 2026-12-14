using System.Text.Json;

namespace FtpUpdater.Client.Services;

/// <summary>
/// 사용자 PC에 저장하는 개인 설정 (예: 아이디 저장).
/// 위치: %AppData%\FtpUpdater\preferences.json
/// 비밀번호나 토큰은 절대 여기에 저장하지 않습니다.
/// </summary>
public class UserPreferences
{
    public string? SavedUsername { get; set; }

    private static string FilePath => Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
        "FtpUpdater", "preferences.json");

    public static UserPreferences Load()
    {
        try
        {
            return File.Exists(FilePath)
                ? JsonSerializer.Deserialize<UserPreferences>(File.ReadAllText(FilePath)) ?? new UserPreferences()
                : new UserPreferences();
        }
        catch (Exception)
        {
            return new UserPreferences(); // 파일이 깨졌으면 그냥 처음 상태로
        }
    }

    public void Save()
    {
        Directory.CreateDirectory(Path.GetDirectoryName(FilePath)!);
        File.WriteAllText(FilePath, JsonSerializer.Serialize(this));
    }
}
