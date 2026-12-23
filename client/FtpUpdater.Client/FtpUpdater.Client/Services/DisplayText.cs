namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// 화면에 보여줄 글자로 바꾸는 도우미. 여러 화면(Form1, UploadHistoryForm)이 같이 씁니다.
    /// </summary>
    public static class DisplayText
    {
        /// <summary>바이트 수를 "1.2 MB" 같은 읽기 쉬운 글자로 바꿉니다.</summary>
        public static string FileSize(long bytes)
        {
            if (bytes >= 1024L * 1024 * 1024)
            {
                return (bytes / (1024.0 * 1024 * 1024)).ToString("0.#") + " GB";
            }
            if (bytes >= 1024L * 1024)
            {
                return (bytes / (1024.0 * 1024)).ToString("0.#") + " MB";
            }
            if (bytes >= 1024)
            {
                return (bytes / 1024.0).ToString("0.#") + " KB";
            }
            return bytes + " B";
        }

        /// <summary>서버 기록의 작업 값(NEW, OVERWRITE, DOWNLOAD, DELETE, MOVE)을 한국어로 바꿉니다.</summary>
        public static string FileAction(string action)
        {
            if (action == "NEW")
            {
                return "새로 올림";
            }
            if (action == "OVERWRITE")
            {
                return "덮어씀";
            }
            if (action == "DOWNLOAD")
            {
                return "내려받음";
            }
            if (action == "DELETE")
            {
                return "삭제";
            }
            if (action == "MOVE")
            {
                return "옮김";
            }
            return action;
        }

        /// <summary>접속 값(NORMAL, TRANSCODING)을 한국어로 바꿉니다. 모르면(옛 기록 등) "-"</summary>
        public static string UploadMode(string? mode)
        {
            if (mode == Services.UploadMode.Normal)
            {
                return "일반";
            }
            if (mode == Services.UploadMode.Transcoding)
            {
                return "트랜스코딩";
            }
            return "-";
        }

        /// <summary>서버 시각을 내 PC 시간대로 바꿔서 "2026-12-15 14:03:21" 모양으로 보여줍니다.</summary>
        public static string DateTime(DateTimeOffset time)
        {
            return time.ToLocalTime().ToString("yyyy-MM-dd HH:mm:ss");
        }
    }
}
