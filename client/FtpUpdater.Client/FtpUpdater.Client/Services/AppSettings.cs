using System.Text.Json;

namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// 프로그램 설정. exe 옆에 있는 appsettings.json 파일을 읽습니다.
    /// API 서버 주소가 바뀌면 프로그램을 다시 빌드하지 않고 이 파일만 고치면 됩니다.
    /// </summary>
    public class AppSettings
    {
        /// <summary>API 서버 주소</summary>
        public string ApiBaseUrl { get; set; } = "http://localhost:18090";

        public static AppSettings Load()
        {
            string path = Path.Combine(AppContext.BaseDirectory, "appsettings.json");
            if (!File.Exists(path))
            {
                return new AppSettings(); // 파일이 없으면 기본값 사용
            }

            string json = File.ReadAllText(path);
            var options = new JsonSerializerOptions();
            options.PropertyNameCaseInsensitive = true;

            AppSettings? settings = JsonSerializer.Deserialize<AppSettings>(json, options);
            if (settings == null)
            {
                return new AppSettings();
            }
            return settings;
        }
    }
}
