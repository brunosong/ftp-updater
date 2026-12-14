namespace FtpUpdater.Client.Models;

/// <summary>
/// 폴더 한 개의 정보. 나중에 API가 돌려주는 데이터 모양과 맞춥니다.
/// </summary>
/// <param name="Id">폴더 고유 번호</param>
/// <param name="ParentId">상위 폴더 번호 (최상위 폴더면 null)</param>
/// <param name="Name">폴더 이름</param>
/// <param name="FileCount">이 폴더에 들어 있는 파일 수</param>
/// <param name="HasChildren">하위 폴더가 있는지 여부 (트리에 [+] 표시용)</param>
public record FolderItem(long Id, long? ParentId, string Name, int FileCount, bool HasChildren);
