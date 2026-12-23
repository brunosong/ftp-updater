namespace FtpUpdater.Client
{
    partial class LoginForm
    {
        /// <summary>
        ///  Required designer variable.
        /// </summary>
        private System.ComponentModel.IContainer components = null;

        /// <summary>
        ///  Clean up any resources being used.
        /// </summary>
        /// <param name="disposing">true if managed resources should be disposed; otherwise, false.</param>
        protected override void Dispose(bool disposing)
        {
            if (disposing && (components != null))
            {
                components.Dispose();
            }
            base.Dispose(disposing);
        }

        #region Windows Form Designer generated code

        /// <summary>
        ///  Required method for Designer support - do not modify
        ///  the contents of this method with the code editor.
        /// </summary>
        private void InitializeComponent()
        {
            lblTitle = new Label();
            lblSubtitle = new Label();
            lblUsername = new Label();
            txtUsername = new TextBox();
            lblPassword = new Label();
            txtPassword = new TextBox();
            lblUploadMode = new Label();
            cboUploadMode = new ComboBox();
            chkRemember = new CheckBox();
            lblError = new Label();
            btnLogin = new Button();
            lblServer = new Label();
            SuspendLayout();
            //
            // lblTitle
            //
            lblTitle.Font = new Font("맑은 고딕", 18F, FontStyle.Bold);
            lblTitle.ForeColor = Color.White;
            lblTitle.Location = new Point(40, 39);
            lblTitle.Name = "lblTitle";
            lblTitle.Size = new Size(320, 37);
            lblTitle.TabIndex = 0;
            lblTitle.Text = "FTP Updater";
            //
            // lblSubtitle
            //
            lblSubtitle.ForeColor = Color.FromArgb(139, 147, 161);
            lblSubtitle.Location = new Point(40, 78);
            lblSubtitle.Name = "lblSubtitle";
            lblSubtitle.Size = new Size(320, 21);
            lblSubtitle.TabIndex = 1;
            lblSubtitle.Text = "계정으로 로그인하세요.";
            //
            // lblUsername
            //
            lblUsername.Location = new Point(40, 120);
            lblUsername.Name = "lblUsername";
            lblUsername.Size = new Size(320, 19);
            lblUsername.TabIndex = 2;
            lblUsername.Text = "아이디";
            //
            // txtUsername
            //
            txtUsername.BackColor = Color.FromArgb(43, 48, 57);
            txtUsername.BorderStyle = BorderStyle.FixedSingle;
            txtUsername.Font = new Font("맑은 고딕", 11F);
            txtUsername.ForeColor = Color.FromArgb(218, 222, 230);
            txtUsername.Location = new Point(40, 141);
            txtUsername.MaxLength = 50;
            txtUsername.Name = "txtUsername";
            txtUsername.PlaceholderText = "아이디를 입력하세요";
            txtUsername.Size = new Size(320, 27);
            txtUsername.TabIndex = 3;
            //
            // lblPassword
            //
            lblPassword.Location = new Point(40, 186);
            lblPassword.Name = "lblPassword";
            lblPassword.Size = new Size(320, 19);
            lblPassword.TabIndex = 4;
            lblPassword.Text = "비밀번호";
            //
            // txtPassword
            //
            txtPassword.BackColor = Color.FromArgb(43, 48, 57);
            txtPassword.BorderStyle = BorderStyle.FixedSingle;
            txtPassword.Font = new Font("맑은 고딕", 11F);
            txtPassword.ForeColor = Color.FromArgb(218, 222, 230);
            txtPassword.Location = new Point(40, 207);
            txtPassword.MaxLength = 100;
            txtPassword.Name = "txtPassword";
            txtPassword.PlaceholderText = "비밀번호를 입력하세요";
            txtPassword.Size = new Size(320, 27);
            txtPassword.TabIndex = 5;
            txtPassword.UseSystemPasswordChar = true;
            //
            // lblUploadMode
            //
            lblUploadMode.Location = new Point(40, 252);
            lblUploadMode.Name = "lblUploadMode";
            lblUploadMode.Size = new Size(320, 19);
            lblUploadMode.TabIndex = 6;
            lblUploadMode.Text = "접속";
            //
            // cboUploadMode
            //
            cboUploadMode.BackColor = Color.FromArgb(43, 48, 57);
            cboUploadMode.DropDownStyle = ComboBoxStyle.DropDownList;
            cboUploadMode.FlatStyle = FlatStyle.Flat;
            cboUploadMode.Font = new Font("맑은 고딕", 11F);
            cboUploadMode.ForeColor = Color.FromArgb(218, 222, 230);
            cboUploadMode.Items.AddRange(new object[] { "일반 (동영상 변환 안 함)", "트랜스코딩 (동영상 변환)" });
            cboUploadMode.Location = new Point(40, 273);
            cboUploadMode.Name = "cboUploadMode";
            cboUploadMode.Size = new Size(320, 28);
            cboUploadMode.TabIndex = 7;
            //
            // chkRemember
            //
            chkRemember.AutoSize = true;
            chkRemember.Location = new Point(40, 318);
            chkRemember.Name = "chkRemember";
            chkRemember.Size = new Size(90, 19);
            chkRemember.TabIndex = 8;
            chkRemember.Text = "아이디 저장";
            chkRemember.UseVisualStyleBackColor = true;
            //
            // lblError
            //
            lblError.ForeColor = Color.FromArgb(244, 135, 113);
            lblError.Location = new Point(40, 346);
            lblError.Name = "lblError";
            lblError.Size = new Size(320, 40);
            lblError.TabIndex = 9;
            lblError.TextAlign = ContentAlignment.MiddleLeft;
            //
            // btnLogin
            //
            btnLogin.BackColor = Color.FromArgb(37, 99, 235);
            btnLogin.Cursor = Cursors.Hand;
            btnLogin.FlatAppearance.BorderColor = Color.FromArgb(37, 99, 235);
            btnLogin.FlatAppearance.BorderSize = 0;
            btnLogin.FlatAppearance.MouseDownBackColor = Color.FromArgb(29, 78, 216);
            btnLogin.FlatAppearance.MouseOverBackColor = Color.FromArgb(59, 118, 245);
            btnLogin.FlatStyle = FlatStyle.Flat;
            btnLogin.Font = new Font("맑은 고딕", 11F, FontStyle.Bold);
            btnLogin.ForeColor = Color.White;
            btnLogin.Location = new Point(40, 392);
            btnLogin.Name = "btnLogin";
            btnLogin.Size = new Size(320, 40);
            btnLogin.TabIndex = 10;
            btnLogin.Text = "로그인";
            btnLogin.UseVisualStyleBackColor = false;
            btnLogin.Click += btnLogin_Click;
            //
            // lblServer
            //
            lblServer.Font = new Font("맑은 고딕", 8.25F);
            lblServer.ForeColor = Color.FromArgb(139, 147, 161);
            lblServer.Location = new Point(40, 450);
            lblServer.Name = "lblServer";
            lblServer.Size = new Size(320, 18);
            lblServer.TabIndex = 11;
            lblServer.Text = "서버:";
            lblServer.TextAlign = ContentAlignment.MiddleCenter;
            //
            // LoginForm
            //
            AcceptButton = btnLogin;
            AutoScaleDimensions = new SizeF(7F, 15F);
            AutoScaleMode = AutoScaleMode.Font;
            BackColor = Color.FromArgb(31, 34, 40);
            ClientSize = new Size(400, 490);
            Controls.Add(lblTitle);
            Controls.Add(lblSubtitle);
            Controls.Add(lblUsername);
            Controls.Add(txtUsername);
            Controls.Add(lblPassword);
            Controls.Add(txtPassword);
            Controls.Add(lblUploadMode);
            Controls.Add(cboUploadMode);
            Controls.Add(chkRemember);
            Controls.Add(lblError);
            Controls.Add(btnLogin);
            Controls.Add(lblServer);
            ForeColor = Color.FromArgb(218, 222, 230);
            FormBorderStyle = FormBorderStyle.FixedSingle;
            MaximizeBox = false;
            MinimizeBox = false;
            Name = "LoginForm";
            StartPosition = FormStartPosition.CenterScreen;
            Text = "로그인 - FTP Updater";
            Load += LoginForm_Load;
            ResumeLayout(false);
            PerformLayout();
        }

        #endregion

        private Label lblTitle;
        private Label lblSubtitle;
        private Label lblUsername;
        private TextBox txtUsername;
        private Label lblPassword;
        private TextBox txtPassword;
        private Label lblUploadMode;
        private ComboBox cboUploadMode;
        private CheckBox chkRemember;
        private Label lblError;
        private Button btnLogin;
        private Label lblServer;
    }
}
