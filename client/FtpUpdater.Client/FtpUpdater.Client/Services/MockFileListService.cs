using FtpUpdater.Client.Models;

namespace FtpUpdater.Client.Services;

/// <summary>
/// 화면 개발용 가짜 데이터. 실제 API 없이도 화면이 동작하는지 확인할 수 있습니다.
/// "미분류" 폴더에는 일부러 파일을 많이 넣어서 스크롤 페이징을 시험해 볼 수 있게 했습니다.
/// </summary>
public class MockFileListService : IFileListService
{
    private readonly List<FolderItem> _folders =
    [
        new(1, null, "images", 1200, true),
        new(11, 1, "banner", 400, false),
        new(12, 1, "product", 800, true),
        new(121, 12, "2026", 500, false),
        new(122, 12, "2025", 300, false),
        new(2, null, "videos", 350, true),
        new(21, 2, "promo", 120, false),
        new(3, null, "documents", 80, false),
        new(4, null, "미분류", 50000, false),
    ];

    public async Task<IReadOnlyList<FolderItem>> GetChildFoldersAsync(long? parentId)
    {
        await Task.Delay(150); // 네트워크 지연 흉내
        return _folders.Where(f => f.ParentId == parentId).ToList();
    }

    public async Task<IReadOnlyList<FileItem>> GetFilesAsync(long folderId, long? afterId, int pageSize)
    {
        await Task.Delay(200); // 네트워크 지연 흉내

        var folder = _folders.FirstOrDefault(f => f.Id == folderId);
        if (folder is null) return [];

        // 파일 번호 = 폴더번호 * 1,000,000 + 순번  (가짜 데이터용 규칙)
        long baseId = folderId * 1_000_000;
        int start = afterId is null ? 0 : (int)(afterId.Value - baseId);
        int end = Math.Min(folder.FileCount, start + pageSize);

        string[] extensions = folder.Name switch
        {
            "videos" or "promo" => ["mp4", "mov"],
            "documents" => ["pdf", "xlsx", "docx"],
            "미분류" => ["jpg", "png", "mp4", "pdf", "zip"],
            _ => ["jpg", "png", "webp"],
        };

        var files = new List<FileItem>();
        for (int i = start + 1; i <= end; i++)
        {
            long id = baseId + i;
            var random = new Random((int)(id % int.MaxValue));
            files.Add(new FileItem(
                Id: id,
                FolderId: folderId,
                Name: $"{folder.Name}_{i:D5}.{extensions[i % extensions.Length]}",
                Size: random.NextInt64(10_000, 50_000_000),
                UpdatedAt: new DateTime(2026, 1, 1).AddMinutes(random.Next(0, 500_000))));
        }
        return files;
    }
}
