using FtpUpdater.Client.Models;

namespace FtpUpdater.Client.Services;

/// <summary>
/// 폴더/파일 목록을 가져오는 기능의 "약속(인터페이스)".
/// 지금은 가짜 데이터(MockFileListService)를 쓰고,
/// Java API가 완성되면 ApiFileListService를 만들어 이것만 바꿔 끼우면 됩니다.
/// 화면(Form1) 코드는 고칠 필요가 없습니다.
/// </summary>
public interface IFileListService
{
    /// <summary>하위 폴더 목록. parentId가 null이면 최상위 폴더들.</summary>
    Task<IReadOnlyList<FolderItem>> GetChildFoldersAsync(long? parentId);

    /// <summary>
    /// 폴더 안의 파일을 pageSize개씩 가져옵니다 (키셋 페이징).
    /// afterId가 null이면 처음부터, 아니면 그 번호 다음부터 가져옵니다.
    /// </summary>
    Task<IReadOnlyList<FileItem>> GetFilesAsync(long folderId, long? afterId, int pageSize);
}
