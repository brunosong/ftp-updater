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

        /// <summary>서버의 작업 값(NEW, OVERWRITE, DELETE)을 한국어로 바꿉니다.</summary>
        public static string UploadAction(string action)
        {
            if (action == "NEW")
            {
                return "새로 올림";
            }
            if (action == "OVERWRITE")
            {
                return "덮어씀";
            }
            if (action == "DELETE")
            {
                return "삭제";
            }
            return action;
        }

        /// <summary>서버의 상태 값(UPLOADING, COMPLETED, FAILED)을 한국어로 바꿉니다.</summary>
        public static string UploadStatus(string status)
        {
            if (status == "UPLOADING")
            {
                return "진행 중";
            }
            if (status == "COMPLETED")
            {
                return "완료";
            }
            if (status == "FAILED")
            {
                return "실패";
            }
            return status;
        }

        /// <summary>서버 시각을 내 PC 시간대로 바꿔서 "2026-12-15 14:03:21" 모양으로 보여줍니다.</summary>
        public static string DateTime(DateTimeOffset time)
        {
            return time.ToLocalTime().ToString("yyyy-MM-dd HH:mm:ss");
        }
    }
}
