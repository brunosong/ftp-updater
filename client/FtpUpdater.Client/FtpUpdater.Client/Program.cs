using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    internal static class Program
    {
        /// <summary>
        ///  프로그램 시작점.
        ///  로그인 창 → (성공하면) 메인 화면 → (로그아웃하면) 다시 로그인 창
        /// </summary>
        [STAThread]
        static void Main()
        {
            // To customize application configuration such as set high DPI settings or default font,
            // see https://aka.ms/applicationconfiguration.
            ApplicationConfiguration.Initialize();

            var settings = AppSettings.Load();
            using var api = new ApiClient(settings.ApiBaseUrl);

            while (true)
            {
                using (var login = new LoginForm(api))
                {
                    // 로그인 창을 그냥 닫으면 프로그램을 끝냅니다.
                    if (login.ShowDialog() != DialogResult.OK) return;
                }

                using var main = new Form1(api);
                Application.Run(main);

                // 로그아웃 버튼으로 닫은 게 아니면(X 버튼) 프로그램을 끝냅니다.
                if (!main.LogoutRequested) return;
                api.Logout();
            }
        }
    }
}
