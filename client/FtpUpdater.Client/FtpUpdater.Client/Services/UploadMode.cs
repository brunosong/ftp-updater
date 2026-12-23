namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// 접속(올리는 길)의 값. 서버와 주고받는 글자 그대로입니다. 화면에는 DisplayText.UploadMode 로 바꿔서 보여줍니다.
    /// 어느 접속으로 올려도 파일은 같은 저장 공간에 들어가서, 목록은 똑같이 보입니다.
    /// </summary>
    public static class UploadMode
    {
        /// <summary>일반: 저장소로 바로 올림. 동영상이 변환되지 않음</summary>
        public const string Normal = "NORMAL";

        /// <summary>트랜스코딩: 서버를 거쳐 업체 FTP 로 올림. 업체가 동영상을 변환함</summary>
        public const string Transcoding = "TRANSCODING";
    }
}
