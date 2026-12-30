using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    internal static class Program
    {
        /// <summary>
        /// 프로그램 시작점.
        /// 흐름: 로그인 창 → (성공하면) 메인 화면 → (로그아웃하면) 다시 로그인 창
        /// </summary>
        [STAThread]
        static void Main()
        {
            // 기본 설정 (글꼴, 화면 배율 등). 기본 글꼴은 .csproj 의 ApplicationDefaultFont 에 있습니다.
            ApplicationConfiguration.Initialize();

            // 프로그램 전체를 어두운 모드로 (제목 표시줄, 스크롤바, 메뉴 등)
            // .NET 에서 아직 "시험 기능"으로 표시된 기능이라 경고(WFO5001)를 끄고 씁니다.
#pragma warning disable WFO5001
            Application.SetColorMode(SystemColorMode.Dark);
#pragma warning restore WFO5001

            AppSettings settings = AppSettings.Load();
            var api = new ApiClient(settings.ApiBaseUrl);

            while (true)
            {
                // 1) 로그인 창. 로그인하지 않고 닫으면 프로그램 끝.
                var loginForm = new LoginForm(api);
                DialogResult loginResult = loginForm.ShowDialog();
                List<string> uploadModes = loginForm.UploadModes;
                string? selectedUploadMode = loginForm.SelectedUploadMode;
                LoginPageResponse? loginPage = loginForm.LoginPage;
                loginForm.Dispose();
                if (loginResult != DialogResult.OK)
                {
                    return;
                }

                // 2) 메인 화면. 창이 닫힐 때까지 여기서 기다립니다.
                var mainForm = new Form1(api, uploadModes, selectedUploadMode);
                Application.Run(mainForm);

                // 3) X 버튼으로 닫았으면 프로그램 끝. 로그아웃으로 닫았으면 다시 로그인 창으로.
                bool logout = mainForm.LogoutRequested;
                mainForm.Dispose();
                if (!logout)
                {
                    return;
                }
                api.Logout();
                BrowserLogin.OpenLogoutPage(loginPage!); // 로그인에 성공했으므로 언제나 있음
            }
        }
    }
}
