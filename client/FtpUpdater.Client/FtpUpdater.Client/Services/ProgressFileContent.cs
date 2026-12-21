// 이 파일이 하는 일:
//   파일을 보낼 때(PUT) 쓰는 "보낼 내용". 파일을 조금씩 읽어서 보내면서, 지금까지 몇 바이트를 보냈는지 알려 줍니다.
//   화면의 진행 막대(몇 %)를 움직이는 데 씁니다.
//
// 왜 따로 만들었나:
//   기본 StreamContent 는 보내는 중에 "얼마나 보냈는지"를 알려 주지 않습니다.
//   그래서 파일을 80KB 씩 읽어 보내고, 한 번 보낼 때마다 보낸 양을 progress 로 알립니다.
//   파일은 메모리에 다 올리지 않고 80KB 씩만 들고 있습니다.

using System.Net;

namespace FtpUpdater.Client.Services
{
    internal class ProgressFileContent : HttpContent
    {
        private const int ChunkSize = 81920; // 한 번에 읽어 보내는 양 (80KB)

        private readonly FileStream _file;
        private readonly IProgress<long>? _sentBytes;

        /// <param name="file">보낼 파일. 다 보낸 뒤 닫는 것은 부르는 쪽이 합니다.</param>
        /// <param name="sentBytes">지금까지 보낸 바이트 수를 받을 곳. 없으면 null</param>
        public ProgressFileContent(FileStream file, IProgress<long>? sentBytes)
        {
            _file = file;
            _sentBytes = sentBytes;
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
                sentTotal += readCount;
                _sentBytes?.Report(sentTotal);
            }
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
