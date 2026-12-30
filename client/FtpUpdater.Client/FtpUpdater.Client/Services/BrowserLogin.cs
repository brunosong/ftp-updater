using System.Diagnostics;
using System.Net;
using System.Security.Cryptography;
using System.Text;

namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// 로그인 페이지를 PC 의 기본 브라우저로 열고, 결과(교환권)를 돌려받는 클래스. (docs/로그인 방식.md)
    ///
    /// 순서:
    ///   1) 이번 로그인에만 쓸 비밀 난수들을 만들고, 내 PC 안에서만 열리는 주소(127.0.0.1)를 하나 엽니다.
    ///   2) 브라우저로 로그인 페이지를 엽니다. 비밀번호나 인증번호는 그 페이지에만 입력하고, 이 프로그램은 볼 수 없습니다.
    ///   3) 로그인이 끝나면 브라우저가 1)의 주소로 교환권을 가져옵니다.
    /// 교환권을 토큰으로 바꾸는 일은 서버가 합니다. (ApiClient.LoginAsync)
    ///
    /// 실패하면 ApiException 을 던집니다. Message 는 화면에 그대로 보여주면 됩니다.
    /// </summary>
    public static class BrowserLogin
    {
        // 브라우저가 돌아올 포트. 로그인 서버에 등록해 둔 것만 쓸 수 있어서 아무 포트나 쓰지 못합니다.
        // 하나를 다른 프로그램이 쓰고 있을 수 있어 셋을 등록해 두고, 앞에서부터 빈 것을 씁니다.
        private static readonly int[] CallbackPorts = { 18471, 28471, 38471 };

        // 브라우저에서 로그인을 마칠 때까지 기다리는 시간
        private static readonly TimeSpan LoginTimeout = TimeSpan.FromMinutes(3);

        /// <summary>브라우저로 로그인합니다. cancel 로 그만두면 OperationCanceledException</summary>
        public static async Task<LoginRequest> LogInAsync(LoginPageResponse loginPage, CancellationToken cancel)
        {
            string codeVerifier = CreateRandomText();
            string state = CreateRandomText();
            string nonce = CreateRandomText();

            HttpListener listener = OpenCallbackPort(out string redirectUri);
            try
            {
                OpenBrowser(CreateLoginUrl(loginPage, redirectUri, codeVerifier, state, nonce));
                string code = await WaitForCodeAsync(listener, state, cancel);

                var request = new LoginRequest();
                request.Code = code;
                request.CodeVerifier = codeVerifier;
                request.Nonce = nonce;
                request.RedirectUri = redirectUri;
                return request;
            }
            finally
            {
                listener.Close();
            }
        }

        /// <summary>
        /// 브라우저로 로그아웃 페이지를 엽니다.
        /// 이것을 하지 않으면 브라우저에 로그인이 남아서, 다음 사람이 [로그인]을 누를 때 앞사람으로 들어갑니다.
        /// </summary>
        public static void OpenLogoutPage(LoginPageResponse loginPage)
        {
            OpenBrowser(loginPage.EndSessionEndpoint + "?client_id=" + Uri.EscapeDataString(loginPage.ClientId));
        }

        private static HttpListener OpenCallbackPort(out string redirectUri)
        {
            foreach (int port in CallbackPorts)
            {
                var listener = new HttpListener();
                listener.Prefixes.Add("http://127.0.0.1:" + port + "/");
                try
                {
                    listener.Start();
                    redirectUri = "http://127.0.0.1:" + port + "/callback";
                    return listener;
                }
                catch (HttpListenerException)
                {
                    listener.Close(); // 다른 프로그램이 쓰는 포트. 다음 포트로
                }
            }
            throw new ApiException("로그인 결과를 받을 포트(" + string.Join(", ", CallbackPorts)
                + ")를 다른 프로그램이 모두 쓰고 있습니다.\n그 프로그램을 끄고 다시 시도하세요.");
        }

        private static string CreateLoginUrl(LoginPageResponse loginPage, string redirectUri,
            string codeVerifier, string state, string nonce)
        {
            // 비밀 난수(codeVerifier)는 해시만 보냅니다. 원본은 교환권을 바꿀 때 서버가 내서, 로그인을 시작한 쪽임을 증명합니다.
            byte[] hash = SHA256.HashData(Encoding.ASCII.GetBytes(codeVerifier));

            return loginPage.AuthorizationEndpoint
                + "?response_type=code"
                + "&scope=openid"
                + "&client_id=" + Uri.EscapeDataString(loginPage.ClientId)
                + "&redirect_uri=" + Uri.EscapeDataString(redirectUri)
                + "&state=" + state
                + "&nonce=" + nonce
                + "&code_challenge=" + ToUrlText(hash)
                + "&code_challenge_method=S256";
        }

        private static void OpenBrowser(string url)
        {
            // 주소는 서버가 알려 준 값입니다. 웹 주소가 아니면(파일 경로 등) 프로그램이 실행될 수 있어서 열지 않습니다.
            if (!url.StartsWith("https://") && !url.StartsWith("http://"))
            {
                throw new ApiException("로그인 페이지 주소가 올바르지 않습니다. 관리자에게 문의하세요.");
            }

            var start = new ProcessStartInfo(url);
            start.UseShellExecute = true; // 기본 브라우저로 열기
            Process.Start(start);
        }

        /// <summary>브라우저가 교환권을 가져올 때까지 기다립니다.</summary>
        private static async Task<string> WaitForCodeAsync(HttpListener listener, string state, CancellationToken cancel)
        {
            using (var timer = new CancellationTokenSource(LoginTimeout))
            using (var stop = CancellationTokenSource.CreateLinkedTokenSource(timer.Token, cancel))
            {
                while (true)
                {
                    HttpListenerContext context;
                    try
                    {
                        context = await listener.GetContextAsync().WaitAsync(stop.Token);
                    }
                    catch (OperationCanceledException) when (!cancel.IsCancellationRequested)
                    {
                        throw new ApiException("시간 안에 로그인하지 않아 그만두었습니다. 다시 로그인하세요.");
                    }

                    // 내가 시작한 로그인의 답이 아니면 무시하고 계속 기다립니다. (브라우저가 아이콘을 찾는 요청, 예전 탭 등)
                    HttpListenerRequest request = context.Request;
                    if (request.Url!.AbsolutePath != "/callback" || request.QueryString["state"] != state)
                    {
                        context.Response.StatusCode = 404;
                        context.Response.Close();
                        continue;
                    }

                    string? code = request.QueryString["code"];
                    if (string.IsNullOrEmpty(code))
                    {
                        await AnswerAsync(context.Response, "로그인하지 못했습니다. 프로그램으로 돌아가 다시 시도하세요.");
                        throw new ApiException("로그인하지 못했습니다. 다시 시도하세요.");
                    }

                    await AnswerAsync(context.Response, "본인 확인이 끝났습니다. 이 탭을 닫고 FTP Updater 로 돌아가세요.");
                    return code;
                }
            }
        }

        /// <summary>브라우저 탭에 안내 문구를 보여줍니다.</summary>
        private static async Task AnswerAsync(HttpListenerResponse response, string message)
        {
            string html = "<!DOCTYPE html><html lang=\"ko\"><meta charset=\"utf-8\"><title>FTP Updater</title>"
                + "<body style=\"font-family:sans-serif;text-align:center;margin-top:20vh\"><p>" + message + "</p></body></html>";
            byte[] body = Encoding.UTF8.GetBytes(html);

            response.ContentType = "text/html; charset=utf-8";
            response.ContentLength64 = body.Length;
            await response.OutputStream.WriteAsync(body);
            response.Close();
        }

        private static string CreateRandomText()
        {
            return ToUrlText(RandomNumberGenerator.GetBytes(32));
        }

        /// <summary>주소에 넣어도 되는 글자로 바꿉니다. (Base64 에서 + / = 를 뺀 모양)</summary>
        private static string ToUrlText(byte[] bytes)
        {
            return Convert.ToBase64String(bytes).Replace('+', '-').Replace('/', '_').TrimEnd('=');
        }
    }
}
