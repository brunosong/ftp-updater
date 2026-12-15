namespace FtpUpdater.Client.Models
{
    /// <summary>
    /// 파일 한 개의 정보. (서버 GET /api/files 응답)
    /// </summary>
    public class FileItem
    {
        /// <summary>들어 있는 폴더 (예: /images/banner)</summary>
        public string FolderPath { get; set; } = "";

        /// <summary>파일 이름 (다음 페이지를 불러올 때 기준으로도 씀)</summary>
        public string FileName { get; set; } = "";

        /// <summary>파일 크기 (바이트)</summary>
        public long FileSize { get; set; }

        /// <summary>저장소에 적힌 마지막 수정 시각</summary>
        public DateTimeOffset ModifiedAt { get; set; }

        /// <summary>마지막으로 올린 업로드 기록 번호. 이 프로그램을 거치지 않고 생기거나 바뀌었으면 null</summary>
        public long? LastUploadId { get; set; }

        /// <summary>마지막으로 올린 사람. 기록이 없으면 null</summary>
        public string? UploadedBy { get; set; }
    }
}
