// 이 파일이 하는 일:
//   파일을 보낼 때(PUT) 쓰는 "보낼 내용". 파일을 조금씩 읽어서 보내면서, 지금까지 몇 바이트를 보냈는지 알려 줍니다.
//   화면의 진행 막대(몇 %)를 움직이는 데 씁니다.
//
// 왜 따로 만들었나:
//   기본 StreamContent 는 보내는 중에 "얼마나 보냈는지"를 알려 주지 않습니다.
//   그래서 파일을 80KB 씩 읽어 보내고, 한 번 보낼 때마다 보낸 양을 progress 로 알립니다.
//   파일은 메모리에 다 올리지 않고 80KB 씩만 들고 있습니다.
//
// 멈춘 것을 알아채는 일도 여기서 돕습니다:
//   80KB 를 보낼 때마다 timer 를 처음부터 다시 잽니다. 느려도 움직이고 있으면 계속 보내고,
//   정해진 시간 동안 조금도 못 보내면 timer 가 전송을 그만두게 합니다.

using System.Net;

namespace FtpUpdater.Client.Services
{
    internal class ProgressFileContent : HttpContent
    {
        private const int ChunkSize = 81920; // 한 번에 읽어 보내는 양 (80KB)

        private readonly FileStream _file;
        private readonly IProgress<long>? _sentBytes;
        private readonly CancellationTokenSource _timer;
        private readonly TimeSpan _stallTimeout;
        private readonly TimeSpan _finishTimeout;

        /// <param name="file">보낼 파일. 다 보낸 뒤 닫는 것은 부르는 쪽이 합니다.</param>
        /// <param name="sentBytes">지금까지 보낸 바이트 수를 받을 곳. 없으면 null</param>
        /// <param name="timer">이 요청의 시간 제한. 보낼 때마다 다시 잽니다.</param>
        /// <param name="stallTimeout">보내는 동안 멈춰 있어도 되는 최대 시간</param>
        /// <param name="finishTimeout">다 보낸 뒤 받는 쪽의 답을 기다리는 최대 시간</param>
        public ProgressFileContent(FileStream file, IProgress<long>? sentBytes, CancellationTokenSource timer,
            TimeSpan stallTimeout, TimeSpan finishTimeout)
        {
            _file = file;
            _sentBytes = sentBytes;
            _timer = timer;
            _stallTimeout = stallTimeout;
            _finishTimeout = finishTimeout;
        }

        protected override async Task SerializeToStreamAsync(Stream stream, TransportContext? context)
        {
            var buffer = new byte[ChunkSize];
            long sentTotal = 0;
            while (true)
            {
                int readCount = await _file.ReadAsync(buffer, 0, buffer.Length);
                if (readCount == 0)
                {
                    break; // 파일 끝
                }
                await stream.WriteAsync(buffer, 0, readCount);
                _timer.CancelAfter(_stallTimeout); // 움직였으니 처음부터 다시 잼
                sentTotal += readCount;
                _sentBytes?.Report(sentTotal);
            }
            _timer.CancelAfter(_finishTimeout); // 이제부터는 받는 쪽의 답을 기다림
        }

        /// <summary>
        /// 보낼 크기를 미리 알려 줍니다. (Content-Length 헤더)
        /// 저장소의 허가증 주소에는 파일 크기가 서명으로 묶여 있어서 크기를 꼭 붙여야 합니다.
        /// </summary>
        protected override bool TryComputeLength(out long length)
        {
            length = _file.Length;
            return true;
        }
    }
}
