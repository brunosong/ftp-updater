namespace FtpUpdater.Client.Models
{
    /// <summary>
    /// 파일 하나를 전송(업로드)한 결과.
    /// 성공이면 Message 에 "새로 올림" / "덮어씀" 같은 내용이, 실패면 실패 이유가 들어 있습니다.
    /// </summary>
    public class TransferResult
    {
        public bool Success { get; private set; }
        public string Message { get; private set; } = "";

        public static TransferResult Succeeded(string message)
        {
            var result = new TransferResult();
            result.Success = true;
            result.Message = message;
            return result;
        }

        public static TransferResult Failed(string reason)
        {
            var result = new TransferResult();
            result.Success = false;
            result.Message = reason;
            return result;
        }
    }
}
