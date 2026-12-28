using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 로그인 창.
    /// 로그인에 성공하면 DialogResult.OK 로 닫히고, Program.cs 가 메인 화면을 띄웁니다.
    ///
    /// 화면 모양(위치, 색, 글꼴)은 LoginForm.Designer.cs 에 있습니다. (Visual Studio 디자이너에서 수정)
    /// </summary>
    public partial class LoginForm : Form
    {
        private readonly ApiClient _api;
        private readonly UserPreferences _preferences;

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

            // "아이디 저장"을 해뒀으면 아이디를 채우고, 비밀번호 칸에서 시작합니다.
            if (!string.IsNullOrEmpty(_preferences.SavedUsername))
            {
                txtUsername.Text = _preferences.SavedUsername;
                chkRemember.Checked = true;
                ActiveControl = txtPassword;
            }
            else
            {
                ActiveControl = txtUsername;
            }
        }

        /// <summary>[로그인] 버튼을 눌렀을 때 (엔터 키도 같음)</summary>
        private async void btnLogin_Click(object? sender, EventArgs e)
        {
            string username = txtUsername.Text.Trim();
            string password = txtPassword.Text;

            // 1) 빈 칸 확인
            if (username == "")
            {
                lblError.Text = "아이디를 입력하세요.";
                txtUsername.Focus();
                return;
            }
            if (password == "")
            {
                lblError.Text = "비밀번호를 입력하세요.";
                txtPassword.Focus();
                return;
            }

            // 2) 서버에 로그인 요청 (기다리는 동안 버튼을 막아서 두 번 누르지 않게)
            lblError.Text = "";
            btnLogin.Enabled = false;
            btnLogin.Text = "로그인 중...";

            try
            {
                await _api.LoginAsync(username, password);
                UploadModes = await _api.GetUploadModesAsync();
                if (UploadModes.Contains(UploadMode.Transcoding))
                {
                    await _api.LoadFtpConnectionAsync(); // 업체 FTP 로 직접 올릴 때 쓸 접속 정보
                }
            }
            catch (ApiException ex)
            {
                _api.Logout(); // 로그인은 됐는데 접속 목록을 못 받은 경우도 처음부터 다시
                // 실패: 서버가 알려준 이유를 보여주고 다시 입력받기
                lblError.Text = ex.Message;
                btnLogin.Enabled = true;
                btnLogin.Text = "로그인";
                txtPassword.SelectAll();
                txtPassword.Focus();
                return;
            }

            // 3) 접속 정하기
            ChooseUploadMode();

            // 4) 성공: "아이디 저장" 처리 후 창 닫기
            if (chkRemember.Checked)
            {
                _preferences.SavedUsername = username;
            }
            else
            {
                _preferences.SavedUsername = null;
            }
            _preferences.Save();

            DialogResult = DialogResult.OK;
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
