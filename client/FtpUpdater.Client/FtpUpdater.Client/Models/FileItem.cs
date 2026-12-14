namespace FtpUpdater.Client.Models;

/// <summary>
/// 파일 한 개의 정보. 나중에 API가 돌려주는 데이터 모양과 맞춥니다.
/// </summary>
/// <param name="Id">파일 고유 번호 (페이징 기준으로도 사용)</param>
/// <param name="FolderId">파일이 들어 있는 폴더 번호</param>
/// <param name="Name">파일 이름</param>
/// <param name="Size">파일 크기 (바이트)</param>
/// <param name="UpdatedAt">마지막 수정 시각</param>
public record FileItem(long Id, long FolderId, string Name, long Size, DateTime UpdatedAt);
