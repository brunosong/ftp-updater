// 이 파일이 하는 일:
//   트랜스코딩 파일을 업체 FTP 서버로 직접 보냅니다. (FluentFTP 라이브러리 사용)
//   업체는 FTP 로 올린 파일만 동영상 변환을 해 줍니다.
//
// 접속을 다루는 방법:
//   대기열의 파일을 보내는 동안 접속 하나를 계속 다시 쓰고, 다 보내면 닫습니다. (CloseAsync)
//   파일마다 새로 접속하면 접속·로그인을 되풀이하고, 늘 열어 두면 쉬고 있는 PC 도 업체의 접속 한도를 차지합니다.
//
// 여기서는 보내기만 합니다. 정말 들어갔는지 확인하고 기록하는 일은 서버가 합니다. (ApiClient.UploadByFtpAsync)
// 접속 정보(비밀번호)는 화면·로그·오류 메시지에 넣지 않습니다.

using System.Net.Sockets;
using FluentFTP;
using FluentFTP.Exceptions;

namespace FtpUpdater.Client.Services
{
    internal class FtpUploader
    {
        private const int ChunkSize = 81920; // 한 번에 읽어 보내는 양 (80KB)
        private const int ConnectTimeoutMilliseconds = 15 * 1000;

        private readonly TimeSpan _stallTimeout;

        private AsyncFtpClient? _ftp;     // 열려 있는 접속. 없으면 null
        private string _readyFolder = ""; // 이 접속에서 이미 있는 것을 확인한 폴더. 같은 폴더에 여러 개 올릴 때 다시 묻지 않으려고

        /// <param name="stallTimeout">이 시간 동안 조금도 못 보내거나 답이 없으면 그만둡니다.</param>
        public FtpUploader(TimeSpan stallTimeout)
        {
            _stallTimeout = stallTimeout;
        }

        /// <summary>
        /// 접속하고(이미 접속해 있으면 그대로 씀) 올릴 폴더를 준비합니다. 폴더가 없으면 만듭니다.
        /// 여기서 실패하면 파일은 아직 아무것도 바뀌지 않았습니다. 실패하면 ApiException.
        /// </summary>
        public async Task PrepareAsync(FtpConnectionResponse connection, string ftpFolder)
        {
            try
            {
                await ConnectIfNeededAsync(connection);
                if (ftpFolder != _readyFolder)
                {
                    await _ftp!.CreateDirectory(ftpFolder, true); // true: 위 폴더까지. 이미 있으면 아무 일도 하지 않음
                    _readyFolder = ftpFolder;
                }
            }
            catch (FtpAuthenticationException)
            {
                await CloseAsync();
                throw new ApiException("FTP 서버가 로그인을 거절했습니다. 비밀번호가 바뀌었을 수 있으니 로그아웃한 뒤 다시 로그인해 주세요.");
            }
            catch (Exception ex) when (IsNetworkError(ex))
            {
                await CloseAsync();
                throw new ApiException("FTP 서버에 접속하지 못했습니다: " + ex.Message);
            }
        }

        /// <summary>
        /// 파일 내용을 보냅니다. 먼저 PrepareAsync 를 불러야 합니다.
        /// 같은 이름 파일이 있으면 바꿔 씁니다. 메모리에 다 올리지 않고 80KB 씩 보냅니다.
        ///
        /// 실패하면 ApiException. 이때 파일은 안 들어갔을 수도, 다 들어갔을 수도, 잘린 채로 들어갔을 수도 있습니다.
        /// </summary>
        public async Task SendAsync(FileStream file, string ftpFolder, string fileName, IProgress<long> sentBytes)
        {
            using (var timer = new CancellationTokenSource(_stallTimeout))
            {
                try
                {
                    using (Stream ftpStream = await _ftp!.OpenWrite(CombinePath(ftpFolder, fileName), FtpDataType.Binary, false, timer.Token))
                    {
                        await CopyAsync(file, ftpStream, sentBytes, timer);
                    }
                    await CheckDoneAsync(timer.Token);
                }
                catch (OperationCanceledException)
                {
                    await CloseAsync();
                    throw new ApiException("FTP 서버로 보내다가 " + _stallTimeout.TotalMinutes + "분 동안 멈춰 있어서 그만뒀습니다. 네트워크를 확인하고 다시 올려 주세요.");
                }
                catch (Exception ex) when (IsNetworkError(ex))
                {
                    await CloseAsync();
                    throw new ApiException("FTP 서버로 보내지 못했습니다. 다시 올려 주세요: " + ex.Message);
                }
            }
        }

        /// <summary>접속을 닫습니다. 접속이 없으면 아무 일도 하지 않습니다.</summary>
        public async Task CloseAsync()
        {
            if (_ftp == null)
            {
                return;
            }
            AsyncFtpClient ftp = _ftp;
            _ftp = null;
            _readyFolder = "";
            try
            {
                await ftp.DisposeAsync();
            }
            catch (Exception ex) when (IsNetworkError(ex))
            {
                // 이미 끊긴 접속을 닫다가 난 오류. 버리는 접속이라 넘어갑니다.
            }
        }

        private async Task ConnectIfNeededAsync(FtpConnectionResponse connection)
        {
            if (_ftp != null && await _ftp.IsStillConnected())
            {
                return;
            }
            await CloseAsync();

            // 파일 내용이 가는 접속도 우리 쪽에서 엽니다. (패시브 방식. FluentFTP 의 기본값)
            var ftp = new AsyncFtpClient(connection.Host, connection.Username, connection.Password, connection.Port);
            ftp.Encoding = System.Text.Encoding.UTF8; // 한글 파일 이름
            ftp.Config.ConnectTimeout = ConnectTimeoutMilliseconds;
            ftp.Config.ReadTimeout = (int)_stallTimeout.TotalMilliseconds; // 큰 파일을 다 보낸 뒤의 답은 늦게 올 수 있음
            ftp.Config.SocketKeepAlive = true; // 몇 시간 보내는 동안 조용한 명령 접속을 중간 장비가 끊지 않게
            _ftp = ftp;
            await ftp.Connect();
        }

        /// <summary>80KB 씩 읽어 보냅니다. 보낼 때마다 timer 를 처음부터 다시 재서, 느려도 움직이고 있으면 계속 보냅니다.</summary>
        private async Task CopyAsync(FileStream file, Stream ftpStream, IProgress<long> sentBytes, CancellationTokenSource timer)
        {
            var buffer = new byte[ChunkSize];
            long sentTotal = 0;
            while (true)
            {
                int readCount = await file.ReadAsync(buffer, 0, buffer.Length, timer.Token);
                if (readCount == 0)
                {
                    break; // 파일 끝
                }
                await ftpStream.WriteAsync(buffer, 0, readCount, timer.Token);
                timer.CancelAfter(_stallTimeout);
                sentTotal += readCount;
                sentBytes.Report(sentTotal);
            }
        }

        /// <summary>FTP 서버의 "다 받았다"는 답을 기다립니다.</summary>
        private async Task CheckDoneAsync(CancellationToken token)
        {
            FtpReply reply = await _ftp!.GetReply(token);
            if (!reply.Success)
            {
                throw new FtpException("FTP 서버가 거절했습니다. (" + reply.Code + " " + reply.Message + ")");
            }
        }

        private static string CombinePath(string ftpFolder, string fileName)
        {
            return ftpFolder.TrimEnd('/') + "/" + fileName;
        }

        private static bool IsNetworkError(Exception ex)
        {
            return ex is FtpException || ex is IOException || ex is SocketException || ex is TimeoutException
                || ex is ObjectDisposedException;
        }
    }
}
