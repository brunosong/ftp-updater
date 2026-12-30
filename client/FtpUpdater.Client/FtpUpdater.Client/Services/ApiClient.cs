using System.Diagnostics;
using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using FtpUpdater.Client.Models;

namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// Java API 서버와 통신하는 클래스. 서버 호출은 전부 여기에 모읍니다.
    ///
    ///   - 목록    : GET    /api/folders, /api/files     (서버 DB 에서 읽음)
    ///   - 접속    : GET    /api/upload-modes            (내가 고를 수 있는 접속: 일반, 트랜스코딩)
    ///   - 올리기  : POST   /api/uploads 로 먼저 물어봄. 접속과 서버의 저장소에 따라 둘 중 하나
    ///               · 일반 (S3) : 받은 허가증 주소로 저장소에 직접 PUT → POST /api/uploads/{번호}/complete
    ///               · 트랜스코딩 : 업체 FTP 로 직접 보냄 (FtpUploader)
    ///                              POST /api/ftp-uploads → FTP 로 보내기 → POST /api/ftp-uploads/{번호}/complete
    ///                              접속 정보는 로그인할 때 GET /api/ftp-connection 으로 받음
    ///               · 서버가 FTP 접속 정보를 주지 않는 트랜스코딩, 또는 저장소가 SFTP: PUT /api/files?folderPath=&amp;fileName=&amp;mode=  요청 본문이 파일 내용 (서버가 중계)
    ///   - 내려받기: GET    /api/files/content?...       응답 본문이 파일 내용
    ///   - 삭제    : DELETE /api/files?...
    ///   - 폴더 갱신: POST /api/folders/import  저장소에 직접 넣어서 목록에 안 보이는 파일을 보이게 (S3 만)
    ///   - 기록    : GET    /api/records?...          (내 기록만, 기간 최대 한 달)
    ///   - 파일 이력: GET   /api/records/file?...     (파일 하나에 내가 한 일, 전체 기간)
    /// 올리기·내려받기·옮기기·삭제는 서버가 "누가·언제·무엇을" 했는지 기록합니다.
    ///
    /// 로그인에 성공하면 토큰을 들고 있다가, 이후 모든 요청에 자동으로 붙입니다.
    /// (토큰은 메모리에만 있어서 프로그램을 끄면 사라집니다)
    ///
    /// 서버 호출이 실패하면 항상 ApiException 을 던집니다. Message 는 화면에 그대로 보여주면 됩니다.
    /// </summary>
    public class ApiClient
    {
        // 서버 응답을 기다리는 최대 시간
        private static readonly TimeSpan NormalTimeout = TimeSpan.FromSeconds(15);  // 보통 요청
        private static readonly TimeSpan LoginTimeout = TimeSpan.FromSeconds(30);   // 로그인 (서버가 로그인 서버에 여러 번 물어보고 돌아옴)
        private static readonly TimeSpan FolderImportTimeout = TimeSpan.FromMinutes(2); // 폴더 갱신 (서버가 저장소를 훑고 돌아옴)

        // "다 올렸어요"의 답을 기다리는 시간. 서버가 저장소에서 확인하고 파일을 진짜 자리로 옮기는데, 큰 파일은 옮기는 데 오래 걸립니다.
        // 짧게 두면 서버는 성공했는데 화면에는 실패로 보입니다.
        private static readonly TimeSpan CompleteTimeout = TimeSpan.FromMinutes(10);

        // 파일 올리기·내려받기는 전체 시간을 제한하지 않습니다. 큰 동영상은 몇 시간이 걸려도 정상이기 때문입니다.
        // 대신 "이 시간 동안 조금도 움직이지 않으면" 멈춘 것으로 보고 그만둡니다. 80KB 를 보내거나 받을 때마다 처음부터 다시 잽니다.
        private static readonly TimeSpan StallTimeout = TimeSpan.FromMinutes(5);

        // 서버를 거쳐 올릴 때, 다 보낸 뒤 서버가 저장소나 업체 FTP 에 넣는 동안 기다리는 시간.
        // 이때는 얼마나 갔는지 알 수 없어서 길게 둡니다. (50GB 를 20Mbps 로 넣으면 약 5시간 반)
        private static readonly TimeSpan ServerFinishTimeout = TimeSpan.FromHours(6);

        private readonly HttpClient _http;          // 우리 API 서버용 (로그인 토큰이 붙음)
        private readonly HttpClient _storageHttp;   // 파일 저장소(S3)에 직접 올릴 때용 (토큰을 붙이지 않음)
        private readonly FtpUploader _ftpUploader = new FtpUploader(StallTimeout); // 업체 FTP 로 직접 올릴 때용

        // 업체 FTP 접속 정보. 로그인할 때 받아서 메모리에만 둡니다. 비밀번호가 있으니 화면·로그·파일에 남기지 않습니다.
        // null 이면 트랜스코딩 파일을 예전처럼 서버를 거쳐 올립니다.
        private FtpConnectionResponse? _ftpConnection;

        public ApiClient(string baseUrl)
        {
            _storageHttp = new HttpClient();
            _storageHttp.Timeout = Timeout.InfiniteTimeSpan; // 보낼 때마다 시간을 따로 정합니다

            _http = new HttpClient();
            _http.BaseAddress = new Uri(baseUrl);
            _http.Timeout = Timeout.InfiniteTimeSpan; // 요청마다 위의 시간을 따로 정합니다 (SendAsync)

            // 모든 요청에 프로그램 버전을 붙입니다. 서버가 기록에 "어떤 버전으로 했는지" 남깁니다.
            _http.DefaultRequestHeaders.Add("X-Client-Version", GetProgramVersion());
        }

        /// <summary>서버 주소 (화면에 보여주는 용도)</summary>
        public string BaseUrl
        {
            get { return _http.BaseAddress!.ToString(); }
        }

        /// <summary>로그인한 사용자 정보. 로그인 전이면 null.</summary>
        public LoginResponse? CurrentUser { get; private set; }

        // ═════════════════════════ 로그인 ═════════════════════════

        /// <summary>브라우저로 열 로그인 페이지의 정보. 로그인할 때마다 서버에서 새로 받습니다.</summary>
        public async Task<LoginPageResponse> GetLoginPageAsync()
        {
            HttpResponseMessage response = await GetAsync("/api/auth/idp");
            return await ReadBodyAsync<LoginPageResponse>(response);
        }

        /// <summary>브라우저에서 받아 온 교환권으로 로그인. 성공하면 토큰을 저장하고, 이후 요청에 자동으로 붙입니다.</summary>
        public async Task<LoginResponse> LoginAsync(LoginRequest request)
        {
            var httpRequest = new HttpRequestMessage(HttpMethod.Post, "/api/auth/idp-login");
            httpRequest.Content = JsonContent.Create(request);
            HttpResponseMessage response = await SendAsync(httpRequest, LoginTimeout);
            LoginResponse login = await ReadBodyAsync<LoginResponse>(response);

            CurrentUser = login;
            _http.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", login.AccessToken);
            return login;
        }

        /// <summary>
        /// 업체 FTP 접속 정보를 받아 둡니다. 로그인한 뒤, 트랜스코딩 접속을 쓸 수 있는 사람만 부릅니다.
        /// 서버가 직접 올리기를 켜지 않았으면 받지 않은 것으로 둡니다. (서버를 거쳐 올림)
        /// </summary>
        public async Task LoadFtpConnectionAsync()
        {
            HttpResponseMessage response = await GetAsync("/api/ftp-connection");
            FtpConnectionResponse connection = await ReadBodyAsync<FtpConnectionResponse>(response);
            _ftpConnection = null;
            if (connection.Available)
            {
                _ftpConnection = connection;
            }
        }

        /// <summary>로그아웃: 들고 있던 토큰과 FTP 접속 정보를 버립니다.</summary>
        public void Logout()
        {
            CurrentUser = null;
            _ftpConnection = null;
            _http.DefaultRequestHeaders.Authorization = null;
        }

        // ═════════════════════════ 폴더·파일 목록 ═════════════════════════

        /// <summary>
        /// parentPath 바로 아래 폴더를 이름순으로 size 개까지. 맨 위 폴더들은 "/".
        /// 다음 페이지는 지난 결과의 마지막 폴더 이름을 afterName 으로 넘깁니다. (처음이면 null)
        /// </summary>
        public async Task<List<FolderItem>> GetChildFoldersAsync(string parentPath, string? afterName, int size)
        {
            var query = new List<string>();
            AddQuery(query, "parentPath", parentPath);
            AddQuery(query, "afterName", afterName);
            AddQuery(query, "size", size.ToString());

            HttpResponseMessage response = await GetAsync("/api/folders?" + string.Join("&", query));
            return await ReadBodyAsync<List<FolderItem>>(response);
        }

        /// <summary>
        /// 폴더 안의 파일을 이름순으로 size 개까지.
        /// 다음 페이지는 지난 결과의 마지막 파일 이름을 afterName 으로 넘깁니다. (처음이면 null)
        /// </summary>
        public async Task<List<FileItem>> GetFilesAsync(string folderPath, string? afterName, int size)
        {
            var query = new List<string>();
            AddQuery(query, "folderPath", folderPath);
            AddQuery(query, "afterName", afterName);
            AddQuery(query, "size", size.ToString());

            HttpResponseMessage response = await GetAsync("/api/files?" + string.Join("&", query));
            return await ReadBodyAsync<List<FileItem>>(response);
        }

        // ═════════════════════════ 올리기 ═════════════════════════

        /// <summary>내가 고를 수 있는 접속 (UploadMode 의 값들). 관리자가 허용한 것만 옵니다. 올릴 권한이 없으면 빈 목록</summary>
        public async Task<List<string>> GetUploadModesAsync()
        {
            HttpResponseMessage response = await GetAsync("/api/upload-modes");
            return await ReadBodyAsync<List<string>>(response);
        }

        /// <summary>
        /// 내 PC 의 파일(localPath)을 서버의 folderPath 폴더에 올립니다. 이름은 내 PC 의 파일 이름 그대로입니다.
        /// 같은 이름 파일이 서버에 있으면 덮어씁니다.
        /// 파일은 메모리에 다 올리지 않고, 읽는 대로 보냅니다.
        ///
        /// 순서:
        ///   1) 서버에 "올릴래요"(이름·크기)를 알립니다.
        ///   2) 서버가 직접 올리라고 하면(저장소가 S3) 받은 주소로 저장소에 바로 보내고, 서버에 "다 올렸어요"를 알립니다.
        ///      파일 내용이 서버를 지나가지 않습니다.
        ///   3) 아니면 서버로 보냅니다. 서버가 저장소(SFTP)나 업체 FTP 서버에 넣어 줍니다.
        /// 트랜스코딩이고 FTP 접속 정보를 받아 뒀으면 위 순서 대신 업체 FTP 로 직접 보냅니다. (UploadByFtpAsync)
        ///
        /// 진행 상황은 progress 로 알립니다: "준비 중" → "보내는 중"(보낸 바이트) → "마무리 중".
        /// 단계마다 걸린 시간도 재서 돌려줍니다. 느릴 때 파일 보내기가 느린지, 앞뒤 준비가 느린지 보려고.
        ///
        /// 성공하면 서버가 남긴 기록(Action: NEW 또는 OVERWRITE)과 걸린 시간을 돌려줍니다.
        /// 서버나 저장소가 거부하면 ApiException, 내 PC 의 파일을 열 수 없으면 IOException / UnauthorizedAccessException
        /// </summary>
        public async Task<UploadResult> UploadFileAsync(string localPath, string folderPath, string uploadMode,
            IProgress<TransferProgress>? progress)
        {
            string fileName = Path.GetFileName(localPath);
            long fileSize = new FileInfo(localPath).Length;
            if (uploadMode == UploadMode.Transcoding && _ftpConnection != null)
            {
                return await UploadByFtpAsync(_ftpConnection, localPath, folderPath, fileName, progress);
            }

            var result = new UploadResult();
            var stopwatch = Stopwatch.StartNew();

            // 1) 올릴래요
            ReportStage(progress, TransferProgress.StagePreparing, 0, fileSize);
            StartUploadResponse started = await StartUploadAsync(folderPath, fileName, fileSize, uploadMode);
            result.PrepareTime = stopwatch.Elapsed;

            // 보낸 바이트 수를 받으면 "보내는 중" 진행 상황으로 바꿔서 알림
            var sentBytes = new Progress<long>(sent => ReportSentBytes(progress, started.Direct, sent, fileSize));
            ReportStage(progress, TransferProgress.StageSending, 0, fileSize);

            // 3) 서버로 보냄 (서버가 저장소나 FTP 서버에 넣을 때까지가 "보내기"에 들어감)
            if (!started.Direct)
            {
                stopwatch.Restart();
                result.Record = await UploadThroughServerAsync(localPath, folderPath, fileName, uploadMode, sentBytes);
                result.SendTime = stopwatch.Elapsed;
                return result;
            }

            // 2) 저장소가 S3: 저장소로 직접 보내고, 다 올렸다고 알림
            stopwatch.Restart();
            await PutToStorageAsync(started.UploadUrl!, localPath, sentBytes);
            result.SendTime = stopwatch.Elapsed;

            ReportStage(progress, TransferProgress.StageFinishing, fileSize, fileSize);
            stopwatch.Restart();
            result.Record = await CompleteUploadAsync(started.UploadId!);
            result.FinishTime = stopwatch.Elapsed;
            return result;
        }

        /// <summary>
        /// 트랜스코딩 파일을 업체 FTP 로 직접 올립니다. 파일 내용이 우리 서버를 지나가지 않습니다.
        ///
        /// 순서: 서버에 "올릴래요" → FTP 로 보냄 → 서버에 "다 올렸어요" → 서버가 저장소에서 확인하고 기록
        ///
        /// 보내다가 실패해도 "다 올렸어요"를 한 번 물어봅니다. 파일은 다 들어갔는데 FTP 의 답만 못 받았을 수 있어서입니다.
        /// 서버가 들어간 것을 확인하면 성공이고, 아니면 보내다가 난 오류를 알립니다.
        /// </summary>
        private async Task<UploadResult> UploadByFtpAsync(FtpConnectionResponse connection, string localPath, string folderPath,
            string fileName, IProgress<TransferProgress>? progress)
        {
            var result = new UploadResult();
            var stopwatch = Stopwatch.StartNew();
            using (FileStream file = File.OpenRead(localPath))
            {
                long fileSize = file.Length;
                ReportStage(progress, TransferProgress.StagePreparing, 0, fileSize);
                StartFtpUploadResponse started = await StartFtpUploadAsync(folderPath, fileName, fileSize);
                await _ftpUploader.PrepareAsync(connection, started.FtpFolder);
                result.PrepareTime = stopwatch.Elapsed;

                var sentBytes = new Progress<long>(sent => ReportSentBytes(progress, false, sent, fileSize));
                ReportStage(progress, TransferProgress.StageSending, 0, fileSize);
                stopwatch.Restart();
                ApiException? sendError = null;
                try
                {
                    await _ftpUploader.SendAsync(file, started.FtpFolder, fileName, sentBytes);
                }
                catch (ApiException ex)
                {
                    sendError = ex;
                }
                result.SendTime = stopwatch.Elapsed;

                ReportStage(progress, TransferProgress.StageFinishing, fileSize, fileSize);
                stopwatch.Restart();
                try
                {
                    result.Record = await CompleteFtpUploadAsync(started.UploadId);
                }
                catch (ApiException) when (sendError != null)
                {
                    throw sendError; // 정말 안 들어갔음. 처음에 난 오류가 진짜 이유
                }
                result.FinishTime = stopwatch.Elapsed;
                return result;
            }
        }

        private async Task<StartFtpUploadResponse> StartFtpUploadAsync(string folderPath, string fileName, long fileSize)
        {
            var body = new StartFtpUploadRequest();
            body.FolderPath = folderPath;
            body.FileName = fileName;
            body.FileSize = fileSize;

            var request = new HttpRequestMessage(HttpMethod.Post, "/api/ftp-uploads");
            request.Content = JsonContent.Create(body);
            HttpResponseMessage response = await SendAsync(request, NormalTimeout);
            return await ReadBodyAsync<StartFtpUploadResponse>(response);
        }

        private async Task<FileRecord> CompleteFtpUploadAsync(string uploadId)
        {
            var request = new HttpRequestMessage(HttpMethod.Post, "/api/ftp-uploads/" + Uri.EscapeDataString(uploadId) + "/complete");
            HttpResponseMessage response = await SendAsync(request, CompleteTimeout);
            return await ReadBodyAsync<FileRecord>(response);
        }

        /// <summary>업체 FTP 접속을 닫습니다. 대기열을 다 보냈을 때 부릅니다. (쉬는 동안 업체의 접속 한도를 차지하지 않게)</summary>
        public async Task CloseFtpAsync()
        {
            await _ftpUploader.CloseAsync();
        }

        /// <summary>
        /// 보낸 바이트 수를 진행 상황으로 알립니다.
        /// 서버로 보낼 때는 다 보낸 뒤에도 서버가 저장소에 넣는 시간이 남아서, 100% 에서 멈춘 것처럼 보이지 않게 "마무리 중"으로 바꿉니다.
        /// </summary>
        private static void ReportSentBytes(IProgress<TransferProgress>? progress, bool direct, long sentBytes, long fileSize)
        {
            if (!direct && sentBytes >= fileSize)
            {
                ReportStage(progress, TransferProgress.StageFinishing, sentBytes, fileSize);
                return;
            }
            ReportStage(progress, TransferProgress.StageSending, sentBytes, fileSize);
        }

        private static void ReportStage(IProgress<TransferProgress>? progress, string stage, long sentBytes, long totalBytes)
        {
            if (progress == null)
            {
                return;
            }
            var value = new TransferProgress();
            value.Stage = stage;
            value.SentBytes = sentBytes;
            value.TotalBytes = totalBytes;
            progress.Report(value);
        }

        /// <summary>서버에 올리기를 시작한다고 알립니다. 저장소가 S3 이면 허가증 주소를 받습니다.</summary>
        private async Task<StartUploadResponse> StartUploadAsync(string folderPath, string fileName, long fileSize, string uploadMode)
        {
            var body = new StartUploadRequest();
            body.FolderPath = folderPath;
            body.FileName = fileName;
            body.FileSize = fileSize;
            body.Mode = uploadMode;

            var request = new HttpRequestMessage(HttpMethod.Post, "/api/uploads");
            request.Content = JsonContent.Create(body);
            HttpResponseMessage response = await SendAsync(request, NormalTimeout);
            return await ReadBodyAsync<StartUploadResponse>(response);
        }

        /// <summary>
        /// 허가증 주소(uploadUrl)로 저장소에 파일을 직접 PUT 합니다.
        ///
        /// 저장소용 HttpClient(_storageHttp)를 따로 씁니다. 서버용(_http)에는 로그인 토큰이 붙어 있어서,
        /// 그걸 쓰면 우리 토큰이 저장소로 가게 되고, 저장소도 그 헤더를 모르는 서명으로 보고 거부합니다.
        ///
        /// 주소에는 파일 크기가 서명으로 묶여 있습니다. 크기(Content-Length)는 HttpClient 가 파일에서 읽어 붙입니다.
        /// 주소 자체가 열쇠라서 오류 메시지에 주소를 넣지 않습니다.
        /// </summary>
        private async Task PutToStorageAsync(string uploadUrl, string localPath, IProgress<long> sentBytes)
        {
            using (FileStream file = File.OpenRead(localPath))
            using (var timer = new CancellationTokenSource(StallTimeout))
            {
                var request = new HttpRequestMessage(HttpMethod.Put, uploadUrl);
                request.Content = new ProgressFileContent(file, sentBytes, timer, StallTimeout, StallTimeout);

                HttpResponseMessage response;
                try
                {
                    response = await _storageHttp.SendAsync(request, timer.Token);
                }
                catch (HttpRequestException)
                {
                    throw new ApiException("파일 저장소에 연결할 수 없습니다.");
                }
                catch (TaskCanceledException)
                {
                    throw new ApiException("파일을 올리다가 " + StallTimeout.TotalMinutes + "분 동안 멈춰 있어서 그만뒀습니다. 네트워크를 확인하고 다시 올려 주세요.");
                }

                using (response)
                {
                    if (response.StatusCode == HttpStatusCode.Forbidden)
                    {
                        throw new ApiException("파일 저장소가 거부했습니다. 올리기 주소가 만료되었거나, 올리는 동안 파일이 바뀌었을 수 있습니다. 다시 올려 주세요.");
                    }
                    if (!response.IsSuccessStatusCode)
                    {
                        throw new ApiException("파일 저장소에 올리지 못했습니다. (" + (int)response.StatusCode + ")");
                    }
                }
            }
        }

        /// <summary>서버에 "다 올렸어요"를 알립니다. 서버가 저장소에서 직접 확인한 뒤 기록을 남기고 돌려줍니다.</summary>
        private async Task<FileRecord> CompleteUploadAsync(string uploadId)
        {
            var request = new HttpRequestMessage(HttpMethod.Post, "/api/uploads/" + Uri.EscapeDataString(uploadId) + "/complete");
            HttpResponseMessage response = await SendAsync(request, CompleteTimeout);
            return await ReadBodyAsync<FileRecord>(response);
        }

        /// <summary>파일을 서버로 보냅니다. 서버가 받아서 저장소(SFTP)나 업체 FTP 서버에 넣습니다. (중계)</summary>
        private async Task<FileRecord> UploadThroughServerAsync(string localPath, string folderPath, string fileName,
            string uploadMode, IProgress<long> sentBytes)
        {
            var query = new List<string>();
            AddQuery(query, "folderPath", folderPath);
            AddQuery(query, "fileName", fileName);
            AddQuery(query, "mode", uploadMode);

            using (FileStream file = File.OpenRead(localPath))
            using (var timer = new CancellationTokenSource(StallTimeout))
            {
                var body = new ProgressFileContent(file, sentBytes, timer, StallTimeout, ServerFinishTimeout);
                body.Headers.ContentType = new MediaTypeHeaderValue("application/octet-stream");

                var request = new HttpRequestMessage(HttpMethod.Put, "/api/files?" + string.Join("&", query));
                request.Content = body;

                HttpResponseMessage response = await SendAsync(request, timer,
                    "파일을 올리다가 오래 멈춰 있어서 그만뒀습니다.\n서버에는 들어갔을 수 있으니, 목록을 확인한 뒤 다시 올려 주세요.");
                return await ReadBodyAsync<FileRecord>(response);
            }
        }

        // ═════════════════════════ 내려받기 ═════════════════════════

        /// <summary>
        /// 서버의 파일을 내려받아 localPath 에 저장합니다. 서버가 "누가 내려받았는지" 기록합니다.
        ///
        /// 순서:
        ///   1) 서버에 "받을래요"를 알립니다. 서버가 권한·목록을 확인하고 기록을 남깁니다.
        ///   2) 서버가 직접 받으라고 하면(저장소가 S3) 받은 주소로 저장소에서 바로 받습니다. 파일 내용이 서버를 지나가지 않습니다.
        ///      아니면(저장소가 SFTP) 예전처럼 서버에서 받습니다.
        ///
        /// 안전하게 저장하는 순서:
        ///   - "파일이름.downloading" 임시 파일로 끝까지 받습니다. (받는 대로 디스크에 써서 메모리에 다 올리지 않음)
        ///   - 받은 크기가 서버가 알려 준 크기와 같은지 확인합니다. (중간에 끊겼는데 성공으로 보이지 않게)
        ///   - 진짜 이름으로 바꿉니다. 같은 이름 파일이 있으면 바꿔 씁니다.
        /// 중간에 실패하면 임시 파일을 지우고, 원래 있던 파일은 그대로 둡니다.
        ///
        /// 서버가 거부하면 ApiException, 내 PC 에 쓸 수 없으면 IOException / UnauthorizedAccessException
        /// </summary>
        public async Task<DownloadResult> DownloadFileAsync(string folderPath, string fileName, string localPath,
            IProgress<TransferProgress>? progress)
        {
            var result = new DownloadResult();
            var stopwatch = Stopwatch.StartNew();

            // 1) 받을래요
            ReportStage(progress, TransferProgress.StagePreparing, 0, 0);
            StartDownloadResponse started = await StartDownloadAsync(folderPath, fileName);
            result.Direct = started.Direct;
            result.PrepareTime = stopwatch.Elapsed;

            long totalBytes = started.FileSize ?? 0;
            var receivedBytes = new Progress<long>(received =>
                ReportStage(progress, TransferProgress.StageReceiving, received, totalBytes));
            ReportStage(progress, TransferProgress.StageReceiving, 0, totalBytes);

            // 2) 받기
            string tempPath = localPath + ".downloading";
            stopwatch.Restart();
            try
            {
                if (started.Direct)
                {
                    await ReceiveFromStorageAsync(started.DownloadUrl!, tempPath, receivedBytes);
                    CheckReceivedSize(tempPath, totalBytes);
                }
                else
                {
                    await ReceiveFromServerAsync(ContentUrl(folderPath, fileName), tempPath, receivedBytes);
                }
                File.Move(tempPath, localPath, true);
            }
            catch (Exception)
            {
                DeleteQuietly(tempPath);
                throw;
            }
            result.ReceiveTime = stopwatch.Elapsed;
            return result;
        }

        /// <summary>서버에 내려받기를 시작한다고 알립니다. 저장소가 S3 이면 허가증 주소를 받습니다. (이때 서버가 기록)</summary>
        private async Task<StartDownloadResponse> StartDownloadAsync(string folderPath, string fileName)
        {
            var body = new StartDownloadRequest();
            body.FolderPath = folderPath;
            body.FileName = fileName;

            var request = new HttpRequestMessage(HttpMethod.Post, "/api/downloads");
            request.Content = JsonContent.Create(body);
            HttpResponseMessage response = await SendAsync(request, NormalTimeout);
            return await ReadBodyAsync<StartDownloadResponse>(response);
        }

        /// <summary>서버를 거쳐 받는 주소 (저장소가 SFTP 일 때)</summary>
        private static string ContentUrl(string folderPath, string fileName)
        {
            var query = new List<string>();
            AddQuery(query, "folderPath", folderPath);
            AddQuery(query, "fileName", fileName);
            return "/api/files/content?" + string.Join("&", query);
        }

        /// <summary>
        /// 허가증 주소로 저장소에서 바로 받아 path 에 씁니다.
        /// 저장소용 HttpClient(_storageHttp)를 씁니다. 우리 로그인 토큰이 저장소로 가지 않게. (PutToStorageAsync 와 같은 이유)
        /// 주소 자체가 열쇠라서 오류 메시지에 주소를 넣지 않습니다.
        /// </summary>
        private async Task ReceiveFromStorageAsync(string downloadUrl, string path, IProgress<long> receivedBytes)
        {
            using (var timer = new CancellationTokenSource(StallTimeout))
            {
                HttpResponseMessage response;
                try
                {
                    // ResponseHeadersRead: 응답 본문을 메모리에 다 받지 않고, 받는 대로 읽을 수 있게 합니다.
                    response = await _storageHttp.GetAsync(downloadUrl, HttpCompletionOption.ResponseHeadersRead, timer.Token);
                }
                catch (HttpRequestException)
                {
                    throw new ApiException("파일 저장소에 연결할 수 없습니다.");
                }
                catch (TaskCanceledException)
                {
                    throw new ApiException("파일 저장소 응답이 너무 늦습니다.");
                }

                using (response)
                {
                    if (response.StatusCode == HttpStatusCode.Forbidden)
                    {
                        throw new ApiException("파일 저장소가 거부했습니다. 내려받기 주소가 만료되었을 수 있습니다. 다시 받아 주세요.");
                    }
                    if (response.StatusCode == HttpStatusCode.NotFound)
                    {
                        throw new ApiException("파일 저장소에 파일이 없습니다. (목록에는 있지만 저장소에서 사라졌을 수 있음)");
                    }
                    if (!response.IsSuccessStatusCode)
                    {
                        throw new ApiException("파일 저장소에서 받지 못했습니다. (" + (int)response.StatusCode + ")");
                    }
                    using (FileStream file = File.Create(path))
                    {
                        await CopyBodyAsync(response, file, receivedBytes, timer);
                    }
                }
            }
        }

        /// <summary>서버(url)에서 파일 내용을 받아 path 에 씁니다. (저장소가 SFTP 일 때)</summary>
        private async Task ReceiveFromServerAsync(string url, string path, IProgress<long> receivedBytes)
        {
            using (var timer = new CancellationTokenSource(StallTimeout))
            {
                HttpResponseMessage response;
                try
                {
                    response = await _http.GetAsync(url, HttpCompletionOption.ResponseHeadersRead, timer.Token);
                }
                catch (HttpRequestException)
                {
                    throw new ApiException("서버에 연결할 수 없습니다.\n(" + BaseUrl + ")");
                }
                catch (TaskCanceledException)
                {
                    throw new ApiException("서버 응답이 너무 늦습니다.\n(" + BaseUrl + ")");
                }

                using (response)
                {
                    await ThrowIfFailedAsync(response);
                    using (FileStream file = File.Create(path))
                    {
                        await CopyBodyAsync(response, file, receivedBytes, timer);
                    }
                }
            }
        }

        /// <summary>
        /// 응답 본문을 80KB 씩 읽어 파일에 쓰고, 받은 양을 알립니다. (메모리에 다 올리지 않음)
        /// 받을 때마다 timer 를 처음부터 다시 재서, 느려도 움직이고 있으면 계속 받습니다.
        /// 받는 도중에 연결이 끊기거나 StallTimeout 동안 멈춰 있으면 ApiException.
        /// </summary>
        private static async Task CopyBodyAsync(HttpResponseMessage response, FileStream file, IProgress<long> receivedBytes,
            CancellationTokenSource timer)
        {
            var buffer = new byte[81920];
            long receivedTotal = 0;
            try
            {
                using (Stream body = await response.Content.ReadAsStreamAsync(timer.Token))
                {
                    while (true)
                    {
                        int readCount = await body.ReadAsync(buffer, 0, buffer.Length, timer.Token);
                        if (readCount == 0)
                        {
                            break; // 끝
                        }
                        await file.WriteAsync(buffer, 0, readCount, timer.Token);
                        timer.CancelAfter(StallTimeout); // 움직였으니 처음부터 다시 잼
                        receivedTotal += readCount;
                        receivedBytes.Report(receivedTotal);
                    }
                }
            }
            catch (HttpRequestException)
            {
                throw new ApiException("파일을 받는 도중에 연결이 끊겼습니다. 다시 시도하세요.");
            }
            catch (HttpIOException)
            {
                // 받는 쪽(네트워크)의 오류만. 내 PC 디스크에 쓰다 난 IOException 은 그대로 올려 보냄 (화면이 "내 PC에 저장할 수 없음")
                throw new ApiException("파일을 받는 도중에 연결이 끊겼습니다. 다시 시도하세요.");
            }
            catch (TaskCanceledException)
            {
                throw new ApiException("파일을 받다가 " + StallTimeout.TotalMinutes + "분 동안 멈춰 있어서 그만뒀습니다. 네트워크를 확인하고 다시 받아 주세요.");
            }
        }

        /// <summary>받은 파일 크기가 서버가 알려 준 크기와 같은지 확인합니다. 다르면 덜 받은 것이라 실패로 봅니다.</summary>
        private static void CheckReceivedSize(string path, long expectedSize)
        {
            long receivedSize = new FileInfo(path).Length;
            if (receivedSize != expectedSize)
            {
                throw new ApiException("파일을 다 받지 못했습니다. (받은 크기 " + receivedSize + " / 목록의 크기 " + expectedSize + ")\n다시 받아 보고, 같으면 저장소의 파일이 프로그램 밖에서 바뀐 것일 수 있습니다.");
            }
        }

        private static void DeleteQuietly(string path)
        {
            try
            {
                File.Delete(path);
            }
            catch (Exception)
            {
                // 임시 파일을 못 지워도 원래 오류를 가리지 않도록 넘어갑니다.
            }
        }

        // ═════════════════════════ 삭제 ═════════════════════════

        /// <summary>
        /// 서버의 파일을 지웁니다. 서버가 "누가·언제 지웠는지" 기록을 남기고, 그 기록을 돌려줍니다.
        /// 서버에 파일이 없거나 저장소가 거부하면 ApiException.
        /// </summary>
        public async Task<FileRecord> DeleteFileAsync(string folderPath, string fileName)
        {
            var query = new List<string>();
            AddQuery(query, "folderPath", folderPath);
            AddQuery(query, "fileName", fileName);

            var request = new HttpRequestMessage(HttpMethod.Delete, "/api/files?" + string.Join("&", query));
            HttpResponseMessage response = await SendAsync(request, NormalTimeout);
            return await ReadBodyAsync<FileRecord>(response);
        }

        // ═════════════════════════ 옮기기 ═════════════════════════

        /// <summary>
        /// 서버 안에서 옮깁니다. fileName 이 있으면 그 파일 하나, null 이면 folderPath 폴더를 통째로(하위 폴더까지).
        /// 서버가 옮긴 파일마다 "누가·언제·어디에서 어디로" 기록을 남깁니다.
        /// 옮길 곳에 같은 이름이 있으면 덮어쓰지 않고 오류(ApiException)가 납니다.
        /// </summary>
        public async Task<MoveResult> MoveAsync(string folderPath, string? fileName, string targetFolderPath)
        {
            var body = new MoveRequest();
            body.FolderPath = folderPath;
            body.FileName = fileName;
            body.TargetFolderPath = targetFolderPath;

            var request = new HttpRequestMessage(HttpMethod.Post, "/api/files/move");
            request.Content = JsonContent.Create(body);
            HttpResponseMessage response = await SendAsync(request, NormalTimeout);
            return await ReadBodyAsync<MoveResult>(response);
        }

        // ═════════════════════════ 폴더 갱신 ═════════════════════════

        /// <summary>
        /// 서버가 저장소의 이 폴더 바로 안을 보고, 목록에 없는 파일과 하위 폴더를 목록에 넣습니다.
        /// (사이버덕 같은 도구로 저장소에 직접 넣어서 화면에 안 보이는 파일을 보이게)
        /// 이미 보이는 파일은 건드리지 않습니다. 새로 보이는 파일의 올린 사람은 "기록 없음"입니다.
        /// 저장소가 S3 가 아니거나, 이 폴더를 이미 불러오는 중이면 오류(ApiException).
        /// </summary>
        public async Task<FolderImportResult> ImportFolderAsync(string folderPath)
        {
            var body = new FolderImportRequest();
            body.FolderPath = folderPath;

            var request = new HttpRequestMessage(HttpMethod.Post, "/api/folders/import");
            request.Content = JsonContent.Create(body);
            // 서버가 첫 조각(최대 2만 개)을 바로 하고 돌아와서 보통 요청보다 넉넉히 기다립니다.
            HttpResponseMessage response = await SendAsync(request, FolderImportTimeout);
            return await ReadBodyAsync<FolderImportResult>(response);
        }

        // ═════════════════════════ 기록 ═════════════════════════

        /// <summary>
        /// 내 기록(올리기·내려받기·옮기기·삭제)을 검색합니다. 최근 것부터 돌려줍니다.
        /// 서버가 로그인한 사람의 기록만 돌려줍니다. (모든 사람의 기록은 관리자 페이지에서)
        /// 기간은 꼭 있어야 하고 최대 한 달입니다. (서버가 확인) 빈 칸("")인 다른 조건은 쓰지 않습니다.
        /// lastRecord: 다음 페이지를 볼 때 지금 목록의 마지막 기록. 첫 페이지면 null
        /// </summary>
        public async Task<List<FileRecord>> SearchRecordsAsync(RecordSearchOptions options, FileRecord? lastRecord, int size)
        {
            // 주소 뒤에 붙일 검색 조건 만들기: ?folderPath=/images&from=2026-11-30T15:00:00Z ...
            var query = new List<string>();
            AddQuery(query, "folderPath", options.FolderPath);
            AddQuery(query, "fileName", options.FileName);
            // 기간: 서버는 UTC 시각만 받습니다. 내 PC 시간대의 날짜를 여기서 UTC 로 바꿉니다.
            //   시작 날짜 그날 0시 이상 ~ 끝 날짜 "다음날" 0시 미만 (끝 날짜 하루도 포함되게)
            AddQuery(query, "from", LocalDateToUtcText(options.From));
            AddQuery(query, "to", LocalDateToUtcText(options.To.AddDays(1)));
            AddNextPageQuery(query, lastRecord, size);

            HttpResponseMessage response = await GetAsync("/api/records?" + string.Join("&", query));
            return await ReadBodyAsync<List<FileRecord>>(response);
        }

        /// <summary>
        /// 파일 하나에 내가 한 일을 기간 없이 모두 봅니다. 최근 것부터 돌려줍니다.
        /// 이 폴더에서 다른 폴더로 옮겨 나간 기록도 나옵니다.
        /// </summary>
        public async Task<List<FileRecord>> GetFileHistoryAsync(string folderPath, string fileName, FileRecord? lastRecord, int size)
        {
            var query = new List<string>();
            query.Add("folderPath=" + Uri.EscapeDataString(folderPath));
            query.Add("fileName=" + Uri.EscapeDataString(fileName)); // 이름이 정확히 같아야 하므로 앞뒤 빈칸도 그대로
            AddNextPageQuery(query, lastRecord, size);

            HttpResponseMessage response = await GetAsync("/api/records/file?" + string.Join("&", query));
            return await ReadBodyAsync<List<FileRecord>>(response);
        }

        /// <summary>몇 개를 가져올지, 어느 기록 다음부터 가져올지를 붙입니다.</summary>
        private static void AddNextPageQuery(List<string> query, FileRecord? lastRecord, int size)
        {
            if (lastRecord != null)
            {
                // 시각은 소수점 아래까지 그대로 보내야 같은 초의 기록을 빠뜨리지 않습니다.
                string lastTime = lastRecord.RecordedAt.UtcDateTime.ToString("yyyy-MM-dd'T'HH:mm:ss.fffffff'Z'");
                AddQuery(query, "beforeTime", lastTime);
                AddQuery(query, "beforeId", lastRecord.Id.ToString());
            }
            AddQuery(query, "size", size.ToString());
        }

        /// <summary>
        /// 내 PC 시간대의 날짜(그날 0시)를 UTC 시각 글자로 바꿉니다.
        /// 예) 한국 PC 에서 2026-12-01 → "2026-11-30T15:00:00Z"
        /// </summary>
        private static string LocalDateToUtcText(DateTime localDate)
        {
            var startOfDayHere = new DateTimeOffset(localDate.Date); // 내 PC 시간대의 0시
            return startOfDayHere.UtcDateTime.ToString("yyyy-MM-dd'T'HH:mm:ss'Z'");
        }

        private static void AddQuery(List<string> query, string name, string? value)
        {
            if (string.IsNullOrWhiteSpace(value))
            {
                return;
            }
            query.Add(name + "=" + Uri.EscapeDataString(value.Trim()));
        }

        // ═════════════════════════ 공통: 보내기 / 받기 ═════════════════════════

        /// <summary>GET 요청.</summary>
        private async Task<HttpResponseMessage> GetAsync(string url)
        {
            var request = new HttpRequestMessage(HttpMethod.Get, url);
            return await SendAsync(request, NormalTimeout);
        }

        /// <summary>
        /// 요청을 보내고 응답을 받습니다. (내려받기만 빼고) 모든 서버 호출이 여기를 지나갑니다.
        /// timeout 안에 응답이 없거나, 연결이 안 되거나, 실패 응답이면 ApiException.
        /// </summary>
        private async Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, TimeSpan timeout)
        {
            using (var timer = new CancellationTokenSource(timeout))
            {
                return await SendAsync(request, timer, "서버 응답이 너무 늦습니다.\n(" + BaseUrl + ")");
            }
        }

        /// <summary>
        /// 위와 같지만 시간을 부르는 쪽이 잽니다. (파일을 보내는 동안 시간을 다시 재야 하는 올리기용)
        /// timer 의 시간이 다 되면 timeoutMessage 로 ApiException.
        /// </summary>
        private async Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationTokenSource timer,
            string timeoutMessage)
        {
            HttpResponseMessage response;
            try
            {
                response = await _http.SendAsync(request, timer.Token);
            }
            catch (HttpRequestException)
            {
                throw new ApiException("서버에 연결할 수 없습니다.\n(" + BaseUrl + ")");
            }
            catch (TaskCanceledException)
            {
                throw new ApiException(timeoutMessage);
            }

            await ThrowIfFailedAsync(response);
            return response;
        }

        /// <summary>성공 응답의 JSON 을 원하는 모양(T)으로 읽습니다.</summary>
        private static async Task<T> ReadBodyAsync<T>(HttpResponseMessage response)
        {
            T? body = await response.Content.ReadFromJsonAsync<T>();
            if (body == null)
            {
                throw new ApiException("서버 응답을 읽을 수 없습니다.");
            }
            return body;
        }

        /// <summary>
        /// 실패 응답(400, 401, 500 등)이면 서버가 보낸 오류 메시지로 ApiException 을 던집니다.
        /// 서버는 오류를 { "code": "...", "message": "..." } 모양으로 보냅니다.
        /// </summary>
        private static async Task ThrowIfFailedAsync(HttpResponseMessage response)
        {
            if (response.IsSuccessStatusCode)
            {
                return;
            }

            try
            {
                ApiError? error = await response.Content.ReadFromJsonAsync<ApiError>();
                if (error != null && !string.IsNullOrWhiteSpace(error.Message))
                {
                    throw new ApiException(error.Message);
                }
            }
            catch (System.Text.Json.JsonException)
            {
                // 오류 응답이 위 모양의 JSON 이 아니면 아래 기본 메시지를 씁니다.
            }
            catch (NotSupportedException)
            {
                // 오류 응답이 JSON 이 아니면(예: HTML) 아래 기본 메시지를 씁니다.
            }

            if (response.StatusCode == HttpStatusCode.Unauthorized)
            {
                throw new ApiException("인증에 실패했습니다. 다시 로그인하세요.");
            }
            throw new ApiException("서버 오류가 발생했습니다. (" + (int)response.StatusCode + ")");
        }

        /// <summary>프로그램 버전 (예: 1.0.0). .csproj 의 Version 값입니다.</summary>
        private static string GetProgramVersion()
        {
            string version = Application.ProductVersion;

            // "1.0.0+abc123" 처럼 뒤에 빌드 정보가 붙어 있으면 앞부분만 씁니다.
            int plusIndex = version.IndexOf('+');
            if (plusIndex >= 0)
            {
                version = version.Substring(0, plusIndex);
            }
            return version;
        }
    }

    // ───────── 서버와 주고받는 데이터 모양 (Java 쪽과 이름을 맞춥니다) ─────────

    /// <summary>브라우저로 열 로그인 페이지의 정보 (받는 것)</summary>
    public class LoginPageResponse
    {
        public string AuthorizationEndpoint { get; set; } = "";  // 로그인 페이지 주소
        public string EndSessionEndpoint { get; set; } = "";     // 로그아웃 페이지 주소
        public string ClientId { get; set; } = "";               // 로그인 서버에 등록한 이 프로그램의 번호
    }

    /// <summary>로그인 요청 (보내는 것). 값은 BrowserLogin 이 만듭니다. 화면·로그에 넣지 마세요.</summary>
    public class LoginRequest
    {
        public string Code { get; set; } = "";          // 로그인 서버가 준 일회용 교환권
        public string CodeVerifier { get; set; } = "";  // 로그인을 시작할 때 만든 비밀 난수의 원본
        public string Nonce { get; set; } = "";         // 이번 로그인의 답인지 서버가 확인하는 값
        public string RedirectUri { get; set; } = "";   // 교환권을 받은 주소
    }

    /// <summary>옮기기 요청 (보내는 것). FileName 이 null 이면 폴더를 통째로 옮김</summary>
    public class MoveRequest
    {
        public string FolderPath { get; set; } = "";
        public string? FileName { get; set; }
        public string TargetFolderPath { get; set; } = "";
    }

    /// <summary>업체 FTP 접속 정보 (받는 것). 비밀번호가 들어 있으니 화면·로그에 넣지 마세요.</summary>
    public class FtpConnectionResponse
    {
        public bool Available { get; set; }          // false 면 직접 올리지 않고 서버를 거쳐 올림
        public string Host { get; set; } = "";
        public int Port { get; set; }
        public string Username { get; set; } = "";
        public string Password { get; set; } = "";
    }

    /// <summary>FTP 직접 올리기 시작 요청 (보내는 것)</summary>
    public class StartFtpUploadRequest
    {
        public string FolderPath { get; set; } = "";
        public string FileName { get; set; } = "";
        public long FileSize { get; set; }
    }

    /// <summary>FTP 직접 올리기 시작 응답 (받는 것)</summary>
    public class StartFtpUploadResponse
    {
        public string UploadId { get; set; } = "";
        public string FtpFolder { get; set; } = "";  // FTP 서버에서 파일을 넣을 폴더
    }

    /// <summary>올리기 시작 요청 (보내는 것)</summary>
    public class StartUploadRequest
    {
        public string Mode { get; set; } = "";       // 접속: UploadMode 의 값
        public string FolderPath { get; set; } = "";
        public string FileName { get; set; } = "";
        public long FileSize { get; set; }
    }

    /// <summary>올리기 시작 응답 (받는 것)</summary>
    /// <summary>올리거나 내려받는 중인 파일 하나의 진행 상황 (화면의 진행 막대용)</summary>
    public class TransferProgress
    {
        public const string StagePreparing = "준비 중";   // 서버에 "올릴래요"·"받을래요"를 알리는 중
        public const string StageSending = "보내는 중";   // 파일 내용을 보내는 중 (올리기)
        public const string StageReceiving = "받는 중";   // 파일 내용을 받는 중 (내려받기)
        public const string StageFinishing = "마무리 중"; // 서버가 저장소에서 확인하고 기록하는 중 (올리기)

        public string Stage { get; set; } = "";
        public long SentBytes { get; set; }   // 지금까지 보내거나 받은 바이트
        public long TotalBytes { get; set; }  // 전체 크기. 모르면 0
    }

    /// <summary>파일 하나를 내려받은 결과: 단계마다 걸린 시간</summary>
    public class DownloadResult
    {
        public bool Direct { get; set; }          // true: 저장소에서 바로 받음, false: 서버를 거쳐 받음
        public TimeSpan PrepareTime { get; set; } // 준비 ("받을래요" 요청)
        public TimeSpan ReceiveTime { get; set; } // 파일 내용 받기
    }

    public class StartDownloadRequest
    {
        public string FolderPath { get; set; } = "";
        public string FileName { get; set; } = "";
    }

    public class StartDownloadResponse
    {
        public bool Direct { get; set; }               // false 면 저장소가 SFTP. 서버를 거쳐 받음
        public string? DownloadUrl { get; set; }       // 허가증 주소. 주소 자체가 열쇠라서 화면·로그에 보여주지 않음
        public DateTimeOffset? ExpiresAt { get; set; }
        public long? FileSize { get; set; }
    }

    /// <summary>파일 하나를 올린 결과: 서버가 남긴 기록 + 단계마다 걸린 시간</summary>
    public class UploadResult
    {
        public FileRecord Record { get; set; } = new FileRecord();
        public TimeSpan PrepareTime { get; set; }  // 준비 ("올릴래요" 요청)
        public TimeSpan SendTime { get; set; }     // 파일 내용 보내기
        public TimeSpan FinishTime { get; set; }   // 마무리 ("다 올렸어요" 요청). 서버를 거쳐 올리면 0
    }

    public class StartUploadResponse
    {
        public bool Direct { get; set; }               // true: 저장소에 직접 올림 (S3), false: 서버로 보냄 (SFTP, FTP)
        public string? UploadId { get; set; }          // 다 올렸다고 알릴 때 쓰는 번호
        public string? UploadUrl { get; set; }         // 허가증 주소. 주소 자체가 열쇠라서 화면·로그에 보여주지 않음
        public DateTimeOffset? ExpiresAt { get; set; } // 주소를 쓸 수 있는 마지막 시각
    }

    /// <summary>옮기기 결과 (받는 것)</summary>
    public class MoveResult
    {
        public string MoveId { get; set; } = "";    // 작업 번호 (이번에 옮긴 파일들의 기록이 같은 번호)
        public string NewPath { get; set; } = "";   // 옮긴 뒤의 경로
        public int FileCount { get; set; }          // 옮긴 파일 수
    }

    /// <summary>폴더 갱신 요청 (보내는 것)</summary>
    public class FolderImportRequest
    {
        public string FolderPath { get; set; } = "";
    }

    /// <summary>폴더 갱신 결과 (받는 것)</summary>
    public class FolderImportResult
    {
        public long Id { get; set; }                 // 작업 번호 (서버의 저장소 점검 작업)
        public string Status { get; set; } = "";     // DONE: 끝남, RUNNING/WAITING: 파일이 많아 서버가 이어서 하는 중, FAILED: 실패
        public long ImportedCount { get; set; }      // 새로 보이게 된 파일 수
        public long MismatchCount { get; set; }      // 크기가 다르거나 이름을 쓸 수 없어 따로 알린 수 (관리자 페이지에서 봄)
        public string? LastError { get; set; }       // 실패 이유
    }

    /// <summary>로그인 응답 (받는 것)</summary>
    public class LoginResponse
    {
        public string AccessToken { get; set; } = "";
        public string TokenType { get; set; } = "";
        public DateTimeOffset ExpiresAt { get; set; }
        public string Username { get; set; } = "";
        public string DisplayName { get; set; } = "";
    }

    /// <summary>기록 검색 조건. 기간은 꼭 있어야 하고, 폴더와 파일 이름은 비워 두면 쓰지 않습니다.</summary>
    public class RecordSearchOptions
    {
        public string? FolderPath { get; set; }
        public string? FileName { get; set; }
        public DateTime From { get; set; }    // 내 PC 날짜. 서버에 보낼 때 UTC 로 바꿈
        public DateTime To { get; set; }      // 내 PC 날짜 (이 날 하루까지 포함)
    }

    /// <summary>기록 한 건 (받는 것). 올리기·내려받기·삭제가 성공할 때마다 서버가 한 줄씩 남깁니다.</summary>
    public class FileRecord
    {
        public long Id { get; set; }

        // 누가
        public string Username { get; set; } = "";
        public string DisplayName { get; set; } = "";

        // 어떻게: "NEW"(새로 올림), "OVERWRITE"(덮어씀), "DOWNLOAD"(내려받음), "DELETE"(지움), "MOVE"(옮김)
        public string Action { get; set; } = "";

        // 어디에, 무엇을
        public string FolderPath { get; set; } = "";
        public string FileName { get; set; } = "";
        public long FileSize { get; set; }

        // 어디서, 어떤 버전으로
        public string? ClientIp { get; set; }
        public string? ClientVersion { get; set; }

        // 언제 (서버 시각)
        public DateTimeOffset RecordedAt { get; set; }

        // 옮기기만: 원래 있던 폴더, 한 번에 옮긴 파일들의 작업 번호 (다른 작업은 null)
        public string? FromFolderPath { get; set; }
        public string? MoveId { get; set; }

        // 올리기만: 어느 접속으로 올렸는지 (UploadMode 의 값. 다른 작업과 옛 기록은 null)
        public string? UploadMode { get; set; }
    }

    /// <summary>서버의 오류 응답</summary>
    public class ApiError
    {
        public string Code { get; set; } = "";
        public string Message { get; set; } = "";
    }

    /// <summary>서버 호출이 실패했을 때 던지는 예외. Message 는 사용자에게 보여줄 문장입니다.</summary>
    public class ApiException : Exception
    {
        public ApiException(string message) : base(message)
        {
        }
    }
}
