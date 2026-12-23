using System.Text.Json;

namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// 사용자 PC에 저장하는 개인 설정 ("아이디 저장" 등).
    /// 저장 위치: %AppData%\FtpUpdater\preferences.json
    /// 비밀번호나 토큰은 절대 여기에 저장하지 않습니다.
    /// </summary>
    public class UserPreferences
    {
        /// <summary>"아이디 저장"을 체크했을 때 저장해 둔 아이디</summary>
        public string? SavedUsername { get; set; }

        /// <summary>메인 화면 "내 PC" 쪽에서 마지막으로 보던 폴더 (다음에 켤 때 그 폴더부터 보여줌)</summary>
        public string? LastLocalFolder { get; set; }

        /// <summary>마지막으로 고른 접속 (UploadMode 의 값). 다음 로그인 창에 골라져 있음</summary>
        public string? LastUploadMode { get; set; }

        private static string GetFilePath()
        {
            string appData = Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData);
            return Path.Combine(appData, "FtpUpdater", "preferences.json");
        }

        public static UserPreferences Load()
        {
            string path = GetFilePath();
            if (!File.Exists(path))
            {
                return new UserPreferences();
            }

            try
            {
                string json = File.ReadAllText(path);
                UserPreferences? preferences = JsonSerializer.Deserialize<UserPreferences>(json);
                if (preferences == null)
                {
                    return new UserPreferences();
                }
                return preferences;
            }
            catch (Exception)
            {
                return new UserPreferences(); // 파일이 깨졌으면 처음 상태로
            }
        }

        public void Save()
        {
            string path = GetFilePath();
            Directory.CreateDirectory(Path.GetDirectoryName(path)!);
            File.WriteAllText(path, JsonSerializer.Serialize(this));
        }
    }
}
