namespace FtpUpdater.Client.Models
{
    /// <summary>
    /// 파일 한 개의 정보.
    /// </summary>
    public class FileItem
    {
        /// <summary>파일 번호 (다음 페이지를 불러올 때 기준으로도 씀)</summary>
        public long Id { get; set; }

        /// <summary>파일이 들어 있는 폴더 번호</summary>
        public long FolderId { get; set; }

        /// <summary>파일 이름</summary>
        public string Name { get; set; } = "";

        /// <summary>파일 크기 (바이트)</summary>
        public long Size { get; set; }

        /// <summary>마지막 수정 시각</summary>
        public DateTime UpdatedAt { get; set; }
    }
}
