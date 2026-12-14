namespace FtpUpdater.Client.Models
{
    /// <summary>
    /// 폴더 한 개의 정보.
    /// </summary>
    public class FolderItem
    {
        /// <summary>폴더 번호</summary>
        public long Id { get; set; }

        /// <summary>상위 폴더 번호 (맨 위 폴더면 null)</summary>
        public long? ParentId { get; set; }

        /// <summary>폴더 이름</summary>
        public string Name { get; set; } = "";

        /// <summary>이 폴더 안의 파일 수</summary>
        public int FileCount { get; set; }

        /// <summary>하위 폴더가 있는지 (트리에서 펼침 표시를 보여줄지 정할 때 씀)</summary>
        public bool HasChildren { get; set; }
    }
}
