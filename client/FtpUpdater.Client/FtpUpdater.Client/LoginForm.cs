using FtpUpdater.Client.Services;
using FtpUpdater.Client.UI;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 로그인 창. 로그인에 성공하면 DialogResult.OK 로 닫힙니다.
    /// </summary>
    public partial class LoginForm : Form
    {
        private readonly ApiClient _api;
        private readonly UserPreferences _preferences = UserPreferences.Load();

        public LoginForm(ApiClient api)
        {
            _api = api;
            InitializeComponent();
            ApplyTheme();
        }

        private void ApplyTheme()
        {
            Theme.UseDarkTitleBar(this);
            BackColor = Theme.SideBarBackground;
            ForeColor = Theme.TextPrimary;
            lblTitle.ForeColor = Theme.TextBright;
            lblSubtitle.ForeColor = Theme.TextSecondary;
            lblServer.ForeColor = Theme.TextSecondary;
            lblServer.Font = new Font(Font.FontFamily, 8.5f);
            lblError.ForeColor = Theme.Danger;

            Theme.StyleInputBox(pnlUsername, txtUsername);
            Theme.StyleInputBox(pnlPassword, txtPassword);
            Theme.StylePrimaryButton(btnLogin);

            chkRemember.FlatStyle = FlatStyle.Flat;
            chkRemember.FlatAppearance.BorderColor = Theme.TextSecondary;
            chkRemember.FlatAppearance.CheckedBackColor = Theme.InputBackground;
        }

        private void LoginForm_Load(object? sender, EventArgs e)
        {
            lblServer.Text = $"서버: {_api.BaseUrl}";

            // "아이디 저장"을 해뒀으면 아이디를 채우고 비밀번호 칸으로 바로 갑니다.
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

        private async void btnLogin_Click(object? sender, EventArgs e)
        {
            string username = txtUsername.Text.Trim();
            string password = txtPassword.Text;

            if (username.Length == 0)
            {
                ShowError("아이디를 입력하세요.");
                txtUsername.Focus();
                return;
            }
            if (password.Length == 0)
            {
                ShowError("비밀번호를 입력하세요.");
                txtPassword.Focus();
                return;
            }

            SetBusy(true);
            try
            {
                await _api.LoginAsync(username, password);

                _preferences.SavedUsername = chkRemember.Checked ? username : null;
                _preferences.Save();

                DialogResult = DialogResult.OK; // 창이 닫히고 메인 화면으로 넘어갑니다
            }
            catch (ApiException ex)
            {
                ShowError(ex.Message);
                txtPassword.SelectAll();
                txtPassword.Focus();
            }
            finally
            {
                if (!IsDisposed) SetBusy(false);
            }
        }

        private void SetBusy(bool busy)
        {
            // Enabled=false로 하면 입력칸이 밝은 회색으로 바뀌어서 ReadOnly로 막습니다.
            txtUsername.ReadOnly = busy;
            txtPassword.ReadOnly = busy;
            chkRemember.Enabled = !busy;
            btnLogin.Enabled = !busy;
            btnLogin.Text = busy ? "로그인 중..." : "로그인";
            UseWaitCursor = busy;
            if (busy) lblError.Text = "";
        }

        private void ShowError(string message) => lblError.Text = message;
    }
}
