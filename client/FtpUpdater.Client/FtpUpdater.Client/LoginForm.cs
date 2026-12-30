using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 로그인 창.
    /// [로그인]을 누르면 PC 의 브라우저에 로그인 페이지가 열립니다. (BrowserLogin) 그동안 버튼은 [취소]가 됩니다.
    /// 로그인에 성공하면 DialogResult.OK 로 닫히고, Program.cs 가 메인 화면을 띄웁니다.
    ///
    /// 화면 모양(위치, 색, 글꼴)은 LoginForm.Designer.cs 에 있습니다. (Visual Studio 디자이너에서 수정)
    /// </summary>
    public partial class LoginForm : Form
    {
        private readonly ApiClient _api;
        private readonly UserPreferences _preferences;

        // 브라우저에서 로그인하기를 기다리는 동안만 있음. [취소]를 누르거나 창을 닫으면 이것으로 그만둡니다.
        private CancellationTokenSource? _waitingForBrowser;

        /// <summary>로그인에 쓴 로그인 페이지의 정보. 로그아웃할 때 씁니다. 로그인하기 전이면 null</summary>
        public LoginPageResponse? LoginPage { get; private set; }

        /// <summary>로그인한 사람이 고를 수 있는 접속들 (관리자가 허용한 것). 올릴 권한이 없으면 비어 있음</summary>
        public List<string> UploadModes { get; private set; } = new List<string>();

        /// <summary>고른 접속 (UploadMode 의 값). 올릴 권한이 없으면 null</summary>
        public string? SelectedUploadMode { get; private set; }

        public LoginForm(ApiClient api)
        {
            InitializeComponent();
            _api = api;
            _preferences = UserPreferences.Load();
        }

        /// <summary>창이 처음 열릴 때</summary>
        private void LoginForm_Load(object? sender, EventArgs e)
        {
            lblServer.Text = "서버: " + _api.BaseUrl;

            // 접속: 지난번에 고른 것. 칸의 순서는 디자이너에서 정한 "일반", "트랜스코딩"
            cboUploadMode.SelectedIndex = 0;
            if (_preferences.LastUploadMode == UploadMode.Transcoding)
            {
                cboUploadMode.SelectedIndex = 1;
            }
        }

        /// <summary>창을 닫으면 브라우저를 기다리던 것도 그만둡니다.</summary>
        private void LoginForm_FormClosing(object? sender, FormClosingEventArgs e)
        {
            _waitingForBrowser?.Cancel();
        }

        /// <summary>[로그인] 버튼을 눌렀을 때. 브라우저를 기다리는 동안에는 [취소] 버튼</summary>
        private async void btnLogin_Click(object? sender, EventArgs e)
        {
            if (_waitingForBrowser != null)
            {
                _waitingForBrowser.Cancel();
                return;
            }

            lblError.Text = "";
            btnLogin.Enabled = false; // 기다리는 동안 두 번 누르지 않게
            btnLogin.Text = "로그인 중...";

            try
            {
                LoginPage = await _api.GetLoginPageAsync();
                LoginRequest request = await LogInWithBrowserAsync(LoginPage);
                await _api.LoginAsync(request);

                UploadModes = await _api.GetUploadModesAsync();
                if (UploadModes.Contains(UploadMode.Transcoding))
                {
                    await _api.LoadFtpConnectionAsync(); // 업체 FTP 로 직접 올릴 때 쓸 접속 정보
                }
            }
            catch (OperationCanceledException)
            {
                ReadyToLogIn(""); // 스스로 그만둔 것이라 오류로 보여주지 않음
                return;
            }
            catch (ApiException ex)
            {
                _api.Logout(); // 로그인은 됐는데 접속 목록을 못 받은 경우도 처음부터 다시
                ReadyToLogIn(ex.Message);
                return;
            }

            ChooseUploadMode();
            _preferences.Save();
            DialogResult = DialogResult.OK;
        }

        /// <summary>브라우저로 로그인 페이지를 열고 결과를 기다립니다. 그동안 버튼을 [취소]로 바꿉니다.</summary>
        private async Task<LoginRequest> LogInWithBrowserAsync(LoginPageResponse loginPage)
        {
            string normalSubtitle = lblSubtitle.Text;
            lblSubtitle.Text = "브라우저에서 로그인을 마쳐 주세요.";
            btnLogin.Text = "취소";
            btnLogin.Enabled = true;

            _waitingForBrowser = new CancellationTokenSource();
            try
            {
                return await BrowserLogin.LogInAsync(loginPage, _waitingForBrowser.Token);
            }
            finally
            {
                _waitingForBrowser.Dispose();
                _waitingForBrowser = null;
                lblSubtitle.Text = normalSubtitle;
                btnLogin.Enabled = false;
                btnLogin.Text = "로그인 중...";
                Activate(); // 브라우저에 가려진 이 창을 앞으로
            }
        }

        /// <summary>다시 로그인할 수 있는 처음 상태로 돌립니다.</summary>
        private void ReadyToLogIn(string errorMessage)
        {
            lblError.Text = errorMessage;
            btnLogin.Text = "로그인";
            btnLogin.Enabled = true;
        }

        /// <summary>
        /// 고른 접속을 쓸 수 있는지 봅니다. 허용되지 않은 접속이면 쓸 수 있는 것으로 바꾸고 꼭 알려 줍니다.
        /// (모르고 일반으로 올리면 동영상이 변환되지 않기 때문)
        /// </summary>
        private void ChooseUploadMode()
        {
            if (UploadModes.Count == 0)
            {
                MessageBox.Show(this, "파일을 올릴 권한이 없습니다. 보기와 내려받기만 됩니다.\n올려야 하면 관리자에게 요청하세요.", "접속",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }

            string wanted = UploadMode.Normal;
            if (cboUploadMode.SelectedIndex == 1)
            {
                wanted = UploadMode.Transcoding;
            }

            if (UploadModes.Contains(wanted))
            {
                SelectedUploadMode = wanted;
            }
            else
            {
                SelectedUploadMode = UploadModes[0];
                MessageBox.Show(this, "\"" + DisplayText.UploadMode(wanted) + "\" 접속은 쓸 수 없어서 \""
                    + DisplayText.UploadMode(SelectedUploadMode) + "\" 접속으로 들어갑니다.", "접속",
                    MessageBoxButtons.OK, MessageBoxIcon.Warning);
            }
            _preferences.LastUploadMode = SelectedUploadMode;
        }
    }
}
