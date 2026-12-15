namespace FtpUpdater.Client
{
    partial class UploadHistoryForm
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
            DataGridViewCellStyle dataGridViewCellStyle1 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle2 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle3 = new DataGridViewCellStyle();
            pnlFilter = new Panel();
            lblUsername = new Label();
            txtUsername = new TextBox();
            lblFolder = new Label();
            txtFolder = new TextBox();
            lblFileName = new Label();
            txtFileName = new TextBox();
            lblFrom = new Label();
            dtpFrom = new DateTimePicker();
            lblTo = new Label();
            dtpTo = new DateTimePicker();
            btnSearch = new Button();
            gridRecords = new DataGridView();
            colStartedAt = new DataGridViewTextBoxColumn();
            colUser = new DataGridViewTextBoxColumn();
            colAction = new DataGridViewTextBoxColumn();
            colFileName = new DataGridViewTextBoxColumn();
            colFileSize = new DataGridViewTextBoxColumn();
            colFolder = new DataGridViewTextBoxColumn();
            colStatus = new DataGridViewTextBoxColumn();
            colClientIp = new DataGridViewTextBoxColumn();
            pnlBottom = new Panel();
            lblCount = new Label();
            btnMore = new Button();
            pnlFilter.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridRecords).BeginInit();
            pnlBottom.SuspendLayout();
            SuspendLayout();
            //
            // pnlFilter
            //
            pnlFilter.BackColor = Color.FromArgb(37, 37, 38);
            pnlFilter.Controls.Add(lblUsername);
            pnlFilter.Controls.Add(txtUsername);
            pnlFilter.Controls.Add(lblFolder);
            pnlFilter.Controls.Add(txtFolder);
            pnlFilter.Controls.Add(lblFileName);
            pnlFilter.Controls.Add(txtFileName);
            pnlFilter.Controls.Add(lblFrom);
            pnlFilter.Controls.Add(dtpFrom);
            pnlFilter.Controls.Add(lblTo);
            pnlFilter.Controls.Add(dtpTo);
            pnlFilter.Controls.Add(btnSearch);
            pnlFilter.Dock = DockStyle.Top;
            pnlFilter.Location = new Point(0, 0);
            pnlFilter.Name = "pnlFilter";
            pnlFilter.Size = new Size(1100, 72);
            pnlFilter.TabIndex = 0;
            //
            // lblUsername
            //
            lblUsername.AutoSize = true;
            lblUsername.ForeColor = Color.FromArgb(157, 157, 157);
            lblUsername.Location = new Point(12, 10);
            lblUsername.Name = "lblUsername";
            lblUsername.Size = new Size(87, 15);
            lblUsername.TabIndex = 0;
            lblUsername.Text = "올린 사람 (아이디)";
            //
            // txtUsername
            //
            txtUsername.BackColor = Color.FromArgb(60, 60, 60);
            txtUsername.BorderStyle = BorderStyle.FixedSingle;
            txtUsername.ForeColor = Color.FromArgb(204, 204, 204);
            txtUsername.Location = new Point(12, 32);
            txtUsername.Name = "txtUsername";
            txtUsername.PlaceholderText = "전체";
            txtUsername.Size = new Size(130, 23);
            txtUsername.TabIndex = 1;
            //
            // lblFolder
            //
            lblFolder.AutoSize = true;
            lblFolder.ForeColor = Color.FromArgb(157, 157, 157);
            lblFolder.Location = new Point(154, 10);
            lblFolder.Name = "lblFolder";
            lblFolder.Size = new Size(115, 15);
            lblFolder.TabIndex = 2;
            lblFolder.Text = "폴더 (하위 폴더 포함)";
            //
            // txtFolder
            //
            txtFolder.BackColor = Color.FromArgb(60, 60, 60);
            txtFolder.BorderStyle = BorderStyle.FixedSingle;
            txtFolder.ForeColor = Color.FromArgb(204, 204, 204);
            txtFolder.Location = new Point(154, 32);
            txtFolder.Name = "txtFolder";
            txtFolder.PlaceholderText = "예: /images";
            txtFolder.Size = new Size(180, 23);
            txtFolder.TabIndex = 3;
            //
            // lblFileName
            //
            lblFileName.AutoSize = true;
            lblFileName.ForeColor = Color.FromArgb(157, 157, 157);
            lblFileName.Location = new Point(346, 10);
            lblFileName.Name = "lblFileName";
            lblFileName.Size = new Size(91, 15);
            lblFileName.TabIndex = 4;
            lblFileName.Text = "파일 이름 (일부)";
            //
            // txtFileName
            //
            txtFileName.BackColor = Color.FromArgb(60, 60, 60);
            txtFileName.BorderStyle = BorderStyle.FixedSingle;
            txtFileName.ForeColor = Color.FromArgb(204, 204, 204);
            txtFileName.Location = new Point(346, 32);
            txtFileName.Name = "txtFileName";
            txtFileName.PlaceholderText = "예: banner";
            txtFileName.Size = new Size(160, 23);
            txtFileName.TabIndex = 5;
            //
            // lblFrom
            //
            lblFrom.AutoSize = true;
            lblFrom.ForeColor = Color.FromArgb(157, 157, 157);
            lblFrom.Location = new Point(518, 10);
            lblFrom.Name = "lblFrom";
            lblFrom.Size = new Size(118, 15);
            lblFrom.TabIndex = 6;
            lblFrom.Text = "시작 날짜 (체크 시 적용)";
            //
            // dtpFrom
            //
            dtpFrom.Format = DateTimePickerFormat.Short;
            dtpFrom.Location = new Point(518, 32);
            dtpFrom.Name = "dtpFrom";
            dtpFrom.ShowCheckBox = true;
            dtpFrom.Checked = false;
            dtpFrom.Size = new Size(140, 23);
            dtpFrom.TabIndex = 7;
            //
            // lblTo
            //
            lblTo.AutoSize = true;
            lblTo.ForeColor = Color.FromArgb(157, 157, 157);
            lblTo.Location = new Point(670, 10);
            lblTo.Name = "lblTo";
            lblTo.Size = new Size(107, 15);
            lblTo.TabIndex = 8;
            lblTo.Text = "끝 날짜 (체크 시 적용)";
            //
            // dtpTo
            //
            dtpTo.Format = DateTimePickerFormat.Short;
            dtpTo.Location = new Point(670, 32);
            dtpTo.Name = "dtpTo";
            dtpTo.ShowCheckBox = true;
            dtpTo.Checked = false;
            dtpTo.Size = new Size(140, 23);
            dtpTo.TabIndex = 9;
            //
            // btnSearch
            //
            btnSearch.BackColor = Color.FromArgb(14, 99, 156);
            btnSearch.Cursor = Cursors.Hand;
            btnSearch.FlatAppearance.BorderColor = Color.FromArgb(14, 99, 156);
            btnSearch.FlatAppearance.BorderSize = 0;
            btnSearch.FlatAppearance.MouseDownBackColor = Color.FromArgb(11, 90, 142);
            btnSearch.FlatAppearance.MouseOverBackColor = Color.FromArgb(17, 119, 187);
            btnSearch.FlatStyle = FlatStyle.Flat;
            btnSearch.ForeColor = Color.White;
            btnSearch.Location = new Point(824, 30);
            btnSearch.Name = "btnSearch";
            btnSearch.Size = new Size(90, 27);
            btnSearch.TabIndex = 10;
            btnSearch.Text = "검색";
            btnSearch.UseVisualStyleBackColor = false;
            btnSearch.Click += btnSearch_Click;
            //
            // gridRecords
            //
            gridRecords.AllowUserToAddRows = false;
            gridRecords.AllowUserToDeleteRows = false;
            gridRecords.AllowUserToResizeRows = false;
            gridRecords.BackgroundColor = Color.FromArgb(30, 30, 30);
            gridRecords.BorderStyle = BorderStyle.None;
            gridRecords.CellBorderStyle = DataGridViewCellBorderStyle.None;
            gridRecords.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
            dataGridViewCellStyle1.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle1.BackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle1.ForeColor = Color.FromArgb(157, 157, 157);
            dataGridViewCellStyle1.Padding = new Padding(8, 0, 0, 0);
            dataGridViewCellStyle1.SelectionBackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle1.SelectionForeColor = Color.FromArgb(157, 157, 157);
            dataGridViewCellStyle1.WrapMode = DataGridViewTriState.False;
            gridRecords.ColumnHeadersDefaultCellStyle = dataGridViewCellStyle1;
            gridRecords.ColumnHeadersHeight = 28;
            gridRecords.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
            gridRecords.Columns.AddRange(new DataGridViewColumn[] { colStartedAt, colUser, colAction, colFileName, colFileSize, colFolder, colStatus, colClientIp });
            dataGridViewCellStyle2.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle2.BackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle2.ForeColor = Color.FromArgb(204, 204, 204);
            dataGridViewCellStyle2.Padding = new Padding(8, 0, 8, 0);
            dataGridViewCellStyle2.SelectionBackColor = Color.FromArgb(4, 57, 94);
            dataGridViewCellStyle2.SelectionForeColor = Color.White;
            dataGridViewCellStyle2.WrapMode = DataGridViewTriState.False;
            gridRecords.DefaultCellStyle = dataGridViewCellStyle2;
            gridRecords.Dock = DockStyle.Fill;
            gridRecords.EnableHeadersVisualStyles = false;
            gridRecords.GridColor = Color.FromArgb(43, 43, 43);
            gridRecords.Location = new Point(0, 72);
            gridRecords.MultiSelect = false;
            gridRecords.Name = "gridRecords";
            gridRecords.ReadOnly = true;
            gridRecords.RowHeadersVisible = false;
            gridRecords.RowTemplate.Height = 26;
            gridRecords.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridRecords.Size = new Size(1100, 508);
            gridRecords.TabIndex = 1;
            gridRecords.CellDoubleClick += gridRecords_CellDoubleClick;
            //
            // colStartedAt
            //
            colStartedAt.HeaderText = "시각";
            colStartedAt.Name = "colStartedAt";
            colStartedAt.ReadOnly = true;
            colStartedAt.Width = 150;
            //
            // colUser
            //
            colUser.HeaderText = "올린 사람";
            colUser.Name = "colUser";
            colUser.ReadOnly = true;
            colUser.Width = 130;
            //
            // colAction
            //
            colAction.HeaderText = "작업";
            colAction.Name = "colAction";
            colAction.ReadOnly = true;
            colAction.Width = 85;
            //
            // colFileName
            //
            colFileName.AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill;
            colFileName.HeaderText = "파일 이름";
            colFileName.MinimumWidth = 150;
            colFileName.Name = "colFileName";
            colFileName.ReadOnly = true;
            //
            // colFileSize
            //
            dataGridViewCellStyle3.Alignment = DataGridViewContentAlignment.MiddleRight;
            colFileSize.DefaultCellStyle = dataGridViewCellStyle3;
            colFileSize.HeaderText = "크기";
            colFileSize.Name = "colFileSize";
            colFileSize.ReadOnly = true;
            colFileSize.Width = 85;
            //
            // colFolder
            //
            colFolder.HeaderText = "폴더";
            colFolder.Name = "colFolder";
            colFolder.ReadOnly = true;
            colFolder.Width = 170;
            //
            // colStatus
            //
            colStatus.HeaderText = "결과";
            colStatus.Name = "colStatus";
            colStatus.ReadOnly = true;
            colStatus.Width = 80;
            //
            // colClientIp
            //
            colClientIp.HeaderText = "접속 IP";
            colClientIp.Name = "colClientIp";
            colClientIp.ReadOnly = true;
            colClientIp.Width = 110;
            //
            // pnlBottom
            //
            pnlBottom.BackColor = Color.FromArgb(37, 37, 38);
            pnlBottom.Controls.Add(btnMore);
            pnlBottom.Controls.Add(lblCount);
            pnlBottom.Dock = DockStyle.Bottom;
            pnlBottom.Location = new Point(0, 580);
            pnlBottom.Name = "pnlBottom";
            pnlBottom.Size = new Size(1100, 40);
            pnlBottom.TabIndex = 2;
            //
            // lblCount
            //
            lblCount.Dock = DockStyle.Fill;
            lblCount.ForeColor = Color.FromArgb(157, 157, 157);
            lblCount.Location = new Point(0, 0);
            lblCount.Name = "lblCount";
            lblCount.Padding = new Padding(12, 0, 0, 0);
            lblCount.Size = new Size(1100, 40);
            lblCount.TabIndex = 0;
            lblCount.Text = "줄을 두 번 누르면 자세한 내용(파일 해시, 프로그램 버전, 실패 이유)을 볼 수 있습니다.";
            lblCount.TextAlign = ContentAlignment.MiddleLeft;
            //
            // btnMore
            //
            btnMore.Anchor = AnchorStyles.Top | AnchorStyles.Right;
            btnMore.BackColor = Color.FromArgb(58, 61, 65);
            btnMore.Cursor = Cursors.Hand;
            btnMore.FlatAppearance.BorderColor = Color.FromArgb(58, 61, 65);
            btnMore.FlatAppearance.BorderSize = 0;
            btnMore.FlatAppearance.MouseOverBackColor = Color.FromArgb(80, 84, 89);
            btnMore.FlatStyle = FlatStyle.Flat;
            btnMore.ForeColor = Color.White;
            btnMore.Location = new Point(988, 7);
            btnMore.Name = "btnMore";
            btnMore.Size = new Size(100, 27);
            btnMore.TabIndex = 1;
            btnMore.Text = "더 보기";
            btnMore.UseVisualStyleBackColor = false;
            btnMore.Click += btnMore_Click;
            //
            // UploadHistoryForm
            //
            AcceptButton = btnSearch;
            AutoScaleDimensions = new SizeF(7F, 15F);
            AutoScaleMode = AutoScaleMode.Font;
            BackColor = Color.FromArgb(30, 30, 30);
            ClientSize = new Size(1100, 620);
            Controls.Add(gridRecords);
            Controls.Add(pnlBottom);
            Controls.Add(pnlFilter);
            ForeColor = Color.FromArgb(204, 204, 204);
            MinimizeBox = false;
            MinimumSize = new Size(900, 400);
            Name = "UploadHistoryForm";
            ShowInTaskbar = false;
            StartPosition = FormStartPosition.CenterParent;
            Text = "업로드 기록 - FTP Updater";
            Load += UploadHistoryForm_Load;
            pnlFilter.ResumeLayout(false);
            pnlFilter.PerformLayout();
            ((System.ComponentModel.ISupportInitialize)gridRecords).EndInit();
            pnlBottom.ResumeLayout(false);
            ResumeLayout(false);
        }

        #endregion

        private Panel pnlFilter;
        private Label lblUsername;
        private TextBox txtUsername;
        private Label lblFolder;
        private TextBox txtFolder;
        private Label lblFileName;
        private TextBox txtFileName;
        private Label lblFrom;
        private DateTimePicker dtpFrom;
        private Label lblTo;
        private DateTimePicker dtpTo;
        private Button btnSearch;
        private DataGridView gridRecords;
        private DataGridViewTextBoxColumn colStartedAt;
        private DataGridViewTextBoxColumn colUser;
        private DataGridViewTextBoxColumn colAction;
        private DataGridViewTextBoxColumn colFileName;
        private DataGridViewTextBoxColumn colFileSize;
        private DataGridViewTextBoxColumn colFolder;
        private DataGridViewTextBoxColumn colStatus;
        private DataGridViewTextBoxColumn colClientIp;
        private Panel pnlBottom;
        private Label lblCount;
        private Button btnMore;
    }
}
