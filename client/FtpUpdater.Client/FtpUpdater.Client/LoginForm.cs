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
            }
            catch (ApiException ex)
            {
                // 실패: 서버가 알려준 이유를 보여주고 다시 입력받기
                lblError.Text = ex.Message;
                btnLogin.Enabled = true;
                btnLogin.Text = "로그인";
                txtPassword.SelectAll();
                txtPassword.Focus();
                return;
            }

            // 3) 성공: "아이디 저장" 처리 후 창 닫기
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
    }
}
