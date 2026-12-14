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
            pnlUsername = new Panel();
            txtUsername = new TextBox();
            lblPassword = new Label();
            pnlPassword = new Panel();
            txtPassword = new TextBox();
            chkRemember = new CheckBox();
            lblError = new Label();
            btnLogin = new Button();
            lblServer = new Label();
            pnlUsername.SuspendLayout();
            pnlPassword.SuspendLayout();
            SuspendLayout();
            //
            // lblTitle
            //
            lblTitle.Font = new Font("Malgun Gothic", 18F, FontStyle.Bold);
            lblTitle.Location = new Point(40, 44);
            lblTitle.Name = "lblTitle";
            lblTitle.Size = new Size(320, 42);
            lblTitle.TabIndex = 0;
            lblTitle.Text = "FTP Updater";
            //
            // lblSubtitle
            //
            lblSubtitle.Location = new Point(40, 88);
            lblSubtitle.Name = "lblSubtitle";
            lblSubtitle.Size = new Size(320, 24);
            lblSubtitle.TabIndex = 1;
            lblSubtitle.Text = "계정으로 로그인하세요.";
            //
            // lblUsername
            //
            lblUsername.Location = new Point(40, 136);
            lblUsername.Name = "lblUsername";
            lblUsername.Size = new Size(320, 22);
            lblUsername.TabIndex = 2;
            lblUsername.Text = "아이디";
            //
            // pnlUsername
            //
            pnlUsername.Controls.Add(txtUsername);
            pnlUsername.Location = new Point(40, 160);
            pnlUsername.Name = "pnlUsername";
            pnlUsername.Padding = new Padding(12, 10, 12, 0);
            pnlUsername.Size = new Size(320, 42);
            pnlUsername.TabIndex = 3;
            //
            // txtUsername
            //
            txtUsername.BorderStyle = BorderStyle.None;
            txtUsername.Dock = DockStyle.Fill;
            txtUsername.Font = new Font("Malgun Gothic", 11F);
            txtUsername.Location = new Point(12, 10);
            txtUsername.MaxLength = 50;
            txtUsername.Name = "txtUsername";
            txtUsername.PlaceholderText = "아이디를 입력하세요";
            txtUsername.Size = new Size(296, 20);
            txtUsername.TabIndex = 0;
            //
            // lblPassword
            //
            lblPassword.Location = new Point(40, 216);
            lblPassword.Name = "lblPassword";
            lblPassword.Size = new Size(320, 22);
            lblPassword.TabIndex = 4;
            lblPassword.Text = "비밀번호";
            //
            // pnlPassword
            //
            pnlPassword.Controls.Add(txtPassword);
            pnlPassword.Location = new Point(40, 240);
            pnlPassword.Name = "pnlPassword";
            pnlPassword.Padding = new Padding(12, 10, 12, 0);
            pnlPassword.Size = new Size(320, 42);
            pnlPassword.TabIndex = 5;
            //
            // txtPassword
            //
            txtPassword.BorderStyle = BorderStyle.None;
            txtPassword.Dock = DockStyle.Fill;
            txtPassword.Font = new Font("Malgun Gothic", 11F);
            txtPassword.Location = new Point(12, 10);
            txtPassword.MaxLength = 100;
            txtPassword.Name = "txtPassword";
            txtPassword.PlaceholderText = "비밀번호를 입력하세요";
            txtPassword.Size = new Size(296, 20);
            txtPassword.TabIndex = 0;
            txtPassword.UseSystemPasswordChar = true;
            //
            // chkRemember
            //
            chkRemember.AutoSize = true;
            chkRemember.Location = new Point(40, 296);
            chkRemember.Name = "chkRemember";
            chkRemember.Size = new Size(90, 21);
            chkRemember.TabIndex = 6;
            chkRemember.Text = "아이디 저장";
            chkRemember.UseVisualStyleBackColor = true;
            //
            // lblError
            //
            lblError.Location = new Point(40, 324);
            lblError.Name = "lblError";
            lblError.Size = new Size(320, 42);
            lblError.TabIndex = 7;
            lblError.TextAlign = ContentAlignment.MiddleLeft;
            //
            // btnLogin
            //
            btnLogin.Cursor = Cursors.Hand;
            btnLogin.FlatAppearance.BorderSize = 0;
            btnLogin.FlatStyle = FlatStyle.Flat;
            btnLogin.Font = new Font("Malgun Gothic", 11F, FontStyle.Bold);
            btnLogin.Location = new Point(40, 372);
            btnLogin.Name = "btnLogin";
            btnLogin.Size = new Size(320, 46);
            btnLogin.TabIndex = 8;
            btnLogin.Text = "로그인";
            btnLogin.UseVisualStyleBackColor = false;
            btnLogin.Click += btnLogin_Click;
            //
            // lblServer
            //
            lblServer.Location = new Point(40, 436);
            lblServer.Name = "lblServer";
            lblServer.Size = new Size(320, 20);
            lblServer.TabIndex = 9;
            lblServer.Text = "서버:";
            lblServer.TextAlign = ContentAlignment.MiddleCenter;
            //
            // LoginForm
            //
            AcceptButton = btnLogin;
            AutoScaleDimensions = new SizeF(7F, 17F);
            AutoScaleMode = AutoScaleMode.Font;
            ClientSize = new Size(400, 480);
            Controls.Add(lblTitle);
            Controls.Add(lblSubtitle);
            Controls.Add(lblUsername);
            Controls.Add(pnlUsername);
            Controls.Add(lblPassword);
            Controls.Add(pnlPassword);
            Controls.Add(chkRemember);
            Controls.Add(lblError);
            Controls.Add(btnLogin);
            Controls.Add(lblServer);
            FormBorderStyle = FormBorderStyle.FixedSingle;
            MaximizeBox = false;
            MinimizeBox = false;
            Name = "LoginForm";
            StartPosition = FormStartPosition.CenterScreen;
            Text = "로그인 - FTP Updater";
            Load += LoginForm_Load;
            pnlUsername.ResumeLayout(false);
            pnlUsername.PerformLayout();
            pnlPassword.ResumeLayout(false);
            pnlPassword.PerformLayout();
            ResumeLayout(false);
            PerformLayout();
        }

        #endregion

        private Label lblTitle;
        private Label lblSubtitle;
        private Label lblUsername;
        private Panel pnlUsername;
        private TextBox txtUsername;
        private Label lblPassword;
        private Panel pnlPassword;
        private TextBox txtPassword;
        private CheckBox chkRemember;
        private Label lblError;
        private Button btnLogin;
        private Label lblServer;
    }
}
