namespace FtpUpdater.Client.Models
{
    /// <summary>
    /// 폴더 한 개의 정보. (서버 GET /api/folders 응답)
    /// </summary>
    public class FolderItem
    {
        /// <summary>폴더 경로 (예: /images/banner). 서버에 요청할 때 이 값을 씁니다.</summary>
        public string Path { get; set; } = "";

        /// <summary>폴더 이름 (예: banner)</summary>
        public string Name { get; set; } = "";

        /// <summary>이 폴더 바로 안의 파일 수 (하위 폴더 안의 파일은 세지 않음)</summary>
        public long FileCount { get; set; }

        /// <summary>하위 폴더가 있는지 (트리에서 펼침 표시를 보여줄지 정할 때 씀)</summary>
        public bool HasChildren { get; set; }
    }
}
