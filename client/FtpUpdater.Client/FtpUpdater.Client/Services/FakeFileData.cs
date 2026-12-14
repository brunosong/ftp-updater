using FtpUpdater.Client.Models;

namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// 화면을 만들어 보기 위한 가짜 폴더/파일 데이터.
    ///
    /// 나중에 API에 "폴더 목록", "파일 목록" 기능이 생기면
    /// ApiClient 에 같은 이름의 메서드를 만들고, Form1 에서 이 클래스 대신 ApiClient 를 부르면 됩니다.
    /// </summary>
    public class FakeFileData
    {
        private readonly List<FolderItem> _folders = new List<FolderItem>();

        public FakeFileData()
        {
            AddFolder(1, null, "images", 1200, true);
            AddFolder(11, 1, "banner", 400, false);
            AddFolder(12, 1, "product", 800, true);
            AddFolder(121, 12, "2026", 500, false);
            AddFolder(122, 12, "2025", 300, false);
            AddFolder(2, null, "videos", 350, true);
            AddFolder(21, 2, "promo", 120, false);
            AddFolder(3, null, "documents", 80, false);
            AddFolder(4, null, "미분류", 50000, false); // 파일이 많은 폴더 (스크롤로 더 불러오기 시험용)
        }

        private void AddFolder(long id, long? parentId, string name, int fileCount, bool hasChildren)
        {
            var folder = new FolderItem();
            folder.Id = id;
            folder.ParentId = parentId;
            folder.Name = name;
            folder.FileCount = fileCount;
            folder.HasChildren = hasChildren;
            _folders.Add(folder);
        }

        /// <summary>
        /// 하위 폴더 목록을 돌려줍니다. parentId 가 null 이면 맨 위 폴더들.
        /// </summary>
        public async Task<List<FolderItem>> GetChildFoldersAsync(long? parentId)
        {
            await Task.Delay(150); // 서버에 다녀오는 시간 흉내

            var result = new List<FolderItem>();
            foreach (var folder in _folders)
            {
                if (folder.ParentId == parentId)
                {
                    result.Add(folder);
                }
            }
            return result;
        }

        /// <summary>
        /// 폴더 안의 파일을 pageSize 개씩 돌려줍니다.
        /// afterId 가 null 이면 처음부터, 아니면 그 파일 다음부터 돌려줍니다.
        /// </summary>
        public async Task<List<FileItem>> GetFilesAsync(long folderId, long? afterId, int pageSize)
        {
            await Task.Delay(200); // 서버에 다녀오는 시간 흉내

            var result = new List<FileItem>();
            FolderItem? folder = FindFolder(folderId);
            if (folder == null)
            {
                return result;
            }

            // 가짜 데이터 규칙: 파일 번호 = 폴더번호 * 1,000,000 + 순번
            long baseId = folderId * 1_000_000;
            int start = 0;
            if (afterId != null)
            {
                start = (int)(afterId.Value - baseId);
            }
            int end = Math.Min(folder.FileCount, start + pageSize);

            for (int number = start + 1; number <= end; number++)
            {
                long id = baseId + number;
                var random = new Random((int)(id % int.MaxValue)); // 같은 파일은 항상 같은 값이 나오게

                var file = new FileItem();
                file.Id = id;
                file.FolderId = folderId;
                file.Name = folder.Name + "_" + number.ToString("D5") + GetExtension(number);
                file.Size = random.NextInt64(10_000, 50_000_000);
                file.UpdatedAt = new DateTime(2026, 1, 1).AddMinutes(random.Next(0, 500_000));
                result.Add(file);
            }
            return result;
        }

        private FolderItem? FindFolder(long folderId)
        {
            foreach (var folder in _folders)
            {
                if (folder.Id == folderId)
                {
                    return folder;
                }
            }
            return null;
        }

        private static string GetExtension(int number)
        {
            string[] extensions = { ".jpg", ".png", ".mp4", ".pdf", ".zip" };
            return extensions[number % extensions.Length];
        }
    }
}
