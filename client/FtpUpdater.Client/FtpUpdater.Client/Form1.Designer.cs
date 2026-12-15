namespace FtpUpdater.Client
{
    partial class Form1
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
            components = new System.ComponentModel.Container();
            DataGridViewCellStyle dataGridViewCellStyle1 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle2 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle3 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle4 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle5 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle6 = new DataGridViewCellStyle();
            activityBar = new Panel();
            btnAccount = new Label();
            btnHistory = new Label();
            btnQueue = new Label();
            btnExplorer = new Label();
            splitMain = new SplitContainer();
            treeFolders = new TreeView();
            pnlExplorerHeader = new Panel();
            lblExplorer = new Label();
            btnNewFolder = new Label();
            btnRefresh = new Label();
            btnSync = new Label();
            splitRight = new SplitContainer();
            gridFiles = new DataGridView();
            colFileName = new DataGridViewTextBoxColumn();
            colFileSize = new DataGridViewTextBoxColumn();
            colFileType = new DataGridViewTextBoxColumn();
            colUpdatedAt = new DataGridViewTextBoxColumn();
            colUploadedBy = new DataGridViewTextBoxColumn();
            lblCurrentFolder = new Label();
            pnlTabBar = new Panel();
            btnUpload = new Button();
            lblTab = new Label();
            gridQueue = new DataGridView();
            colQueueFile = new DataGridViewTextBoxColumn();
            colQueueTarget = new DataGridViewTextBoxColumn();
            colQueueProgress = new DataGridViewTextBoxColumn();
            colQueueStatus = new DataGridViewTextBoxColumn();
            pnlQueueHeader = new Panel();
            lblQueue = new Label();
            btnStartUpload = new Button();
            btnClosePanel = new Label();
            statusStrip = new StatusStrip();
            lblStatusUser = new ToolStripStatusLabel();
            lblStatusServer = new ToolStripStatusLabel();
            lblStatus = new ToolStripStatusLabel();
            accountMenu = new ContextMenuStrip(components);
            menuUserName = new ToolStripMenuItem();
            menuSeparator = new ToolStripSeparator();
            menuLogout = new ToolStripMenuItem();
            toolTip = new ToolTip(components);
            activityBar.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitMain).BeginInit();
            splitMain.Panel1.SuspendLayout();
            splitMain.Panel2.SuspendLayout();
            splitMain.SuspendLayout();
            pnlExplorerHeader.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitRight).BeginInit();
            splitRight.Panel1.SuspendLayout();
            splitRight.Panel2.SuspendLayout();
            splitRight.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridFiles).BeginInit();
            pnlTabBar.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridQueue).BeginInit();
            pnlQueueHeader.SuspendLayout();
            statusStrip.SuspendLayout();
            accountMenu.SuspendLayout();
            SuspendLayout();
            //
            // activityBar
            //
            activityBar.BackColor = Color.FromArgb(51, 51, 51);
            activityBar.Controls.Add(btnAccount);
            activityBar.Controls.Add(btnHistory);
            activityBar.Controls.Add(btnQueue);
            activityBar.Controls.Add(btnExplorer);
            activityBar.Dock = DockStyle.Left;
            activityBar.Location = new Point(0, 0);
            activityBar.Name = "activityBar";
            activityBar.Size = new Size(48, 658);
            activityBar.TabIndex = 0;
            //
            // btnAccount
            //
            btnAccount.Dock = DockStyle.Bottom;
            btnAccount.BackColor = Color.FromArgb(51, 51, 51);
            btnAccount.Font = new Font("Segoe MDL2 Assets", 16F);
            btnAccount.ForeColor = Color.FromArgb(157, 157, 157);
            btnAccount.Location = new Point(0, 610);
            btnAccount.Cursor = Cursors.Hand;
            btnAccount.Name = "btnAccount";
            btnAccount.TextAlign = ContentAlignment.MiddleCenter;
            btnAccount.Size = new Size(48, 48);
            btnAccount.TabIndex = 2;
            btnAccount.Text = "\uE77B";
            toolTip.SetToolTip(btnAccount, "계정");
            btnAccount.Click += btnAccount_Click;
            //
            // btnHistory
            //
            btnHistory.BackColor = Color.FromArgb(51, 51, 51);
            btnHistory.Cursor = Cursors.Hand;
            btnHistory.Dock = DockStyle.Top;
            btnHistory.Font = new Font("Segoe MDL2 Assets", 16F);
            btnHistory.ForeColor = Color.FromArgb(157, 157, 157);
            btnHistory.Location = new Point(0, 96);
            btnHistory.Name = "btnHistory";
            btnHistory.Size = new Size(48, 48);
            btnHistory.TabIndex = 3;
            btnHistory.Text = "\uE81C";
            btnHistory.TextAlign = ContentAlignment.MiddleCenter;
            toolTip.SetToolTip(btnHistory, "업로드 기록 보기");
            btnHistory.Click += btnHistory_Click;
            //
            // btnQueue
            //
            btnQueue.Dock = DockStyle.Top;
            btnQueue.BackColor = Color.FromArgb(51, 51, 51);
            btnQueue.Font = new Font("Segoe MDL2 Assets", 16F);
            btnQueue.ForeColor = Color.White;
            btnQueue.Location = new Point(0, 48);
            btnQueue.Cursor = Cursors.Hand;
            btnQueue.Name = "btnQueue";
            btnQueue.TextAlign = ContentAlignment.MiddleCenter;
            btnQueue.Size = new Size(48, 48);
            btnQueue.TabIndex = 1;
            btnQueue.Text = "\uE898";
            toolTip.SetToolTip(btnQueue, "업로드 대기열 열기/닫기");
            btnQueue.Click += btnQueue_Click;
            //
            // btnExplorer
            //
            btnExplorer.Dock = DockStyle.Top;
            btnExplorer.BackColor = Color.FromArgb(51, 51, 51);
            btnExplorer.Font = new Font("Segoe MDL2 Assets", 16F);
            btnExplorer.ForeColor = Color.White;
            btnExplorer.Location = new Point(0, 0);
            btnExplorer.Cursor = Cursors.Hand;
            btnExplorer.Name = "btnExplorer";
            btnExplorer.TextAlign = ContentAlignment.MiddleCenter;
            btnExplorer.Size = new Size(48, 48);
            btnExplorer.TabIndex = 0;
            btnExplorer.Text = "\uED25";
            toolTip.SetToolTip(btnExplorer, "탐색기 열기/닫기");
            btnExplorer.Click += btnExplorer_Click;
            //
            // splitMain
            //
            splitMain.BackColor = Color.FromArgb(43, 43, 43);
            splitMain.Dock = DockStyle.Fill;
            splitMain.Location = new Point(48, 0);
            splitMain.Name = "splitMain";
            //
            // splitMain.Panel1
            //
            splitMain.Panel1.BackColor = Color.FromArgb(37, 37, 38);
            splitMain.Panel1.Controls.Add(treeFolders);
            splitMain.Panel1.Controls.Add(pnlExplorerHeader);
            //
            // splitMain.Panel2
            //
            splitMain.Panel2.BackColor = Color.FromArgb(30, 30, 30);
            splitMain.Panel2.Controls.Add(splitRight);
            splitMain.Size = new Size(1152, 658);
            splitMain.SplitterDistance = 260;
            splitMain.SplitterWidth = 3;
            splitMain.TabIndex = 1;
            splitMain.TabStop = false;
            //
            // treeFolders
            //
            treeFolders.BackColor = Color.FromArgb(37, 37, 38);
            treeFolders.BorderStyle = BorderStyle.None;
            treeFolders.Dock = DockStyle.Fill;
            treeFolders.ForeColor = Color.FromArgb(204, 204, 204);
            treeFolders.FullRowSelect = true;
            treeFolders.HideSelection = false;
            treeFolders.Indent = 14;
            treeFolders.ItemHeight = 24;
            treeFolders.Location = new Point(0, 35);
            treeFolders.Name = "treeFolders";
            treeFolders.ShowLines = false;
            treeFolders.Size = new Size(260, 623);
            treeFolders.TabIndex = 1;
            treeFolders.BeforeExpand += treeFolders_BeforeExpand;
            treeFolders.AfterSelect += treeFolders_AfterSelect;
            //
            // pnlExplorerHeader
            //
            pnlExplorerHeader.Controls.Add(lblExplorer);
            pnlExplorerHeader.Controls.Add(btnNewFolder);
            pnlExplorerHeader.Controls.Add(btnRefresh);
            pnlExplorerHeader.Controls.Add(btnSync);
            pnlExplorerHeader.Dock = DockStyle.Top;
            pnlExplorerHeader.Location = new Point(0, 0);
            pnlExplorerHeader.Name = "pnlExplorerHeader";
            pnlExplorerHeader.Padding = new Padding(0, 0, 6, 0);
            pnlExplorerHeader.Size = new Size(260, 35);
            pnlExplorerHeader.TabIndex = 0;
            //
            // lblExplorer
            //
            lblExplorer.Dock = DockStyle.Fill;
            lblExplorer.Font = new Font("맑은 고딕", 8.25F, FontStyle.Bold);
            lblExplorer.ForeColor = Color.FromArgb(157, 157, 157);
            lblExplorer.Location = new Point(0, 0);
            lblExplorer.Name = "lblExplorer";
            lblExplorer.Padding = new Padding(12, 0, 0, 0);
            lblExplorer.Size = new Size(190, 35);
            lblExplorer.TabIndex = 0;
            lblExplorer.Text = "탐색기";
            lblExplorer.TextAlign = ContentAlignment.MiddleLeft;
            //
            // btnNewFolder
            //
            btnNewFolder.Dock = DockStyle.Right;
            btnNewFolder.BackColor = Color.FromArgb(37, 37, 38);
            btnNewFolder.Font = new Font("Segoe MDL2 Assets", 10F);
            btnNewFolder.Location = new Point(190, 0);
            btnNewFolder.Cursor = Cursors.Hand;
            btnNewFolder.Name = "btnNewFolder";
            btnNewFolder.TextAlign = ContentAlignment.MiddleCenter;
            btnNewFolder.Size = new Size(32, 35);
            btnNewFolder.TabIndex = 1;
            btnNewFolder.Text = "\uE8F4";
            toolTip.SetToolTip(btnNewFolder, "새 폴더");
            btnNewFolder.Click += btnNewFolder_Click;
            //
            // btnRefresh
            //
            btnRefresh.Dock = DockStyle.Right;
            btnRefresh.BackColor = Color.FromArgb(37, 37, 38);
            btnRefresh.Font = new Font("Segoe MDL2 Assets", 10F);
            btnRefresh.Location = new Point(222, 0);
            btnRefresh.Cursor = Cursors.Hand;
            btnRefresh.Name = "btnRefresh";
            btnRefresh.TextAlign = ContentAlignment.MiddleCenter;
            btnRefresh.Size = new Size(32, 35);
            btnRefresh.TabIndex = 2;
            btnRefresh.Text = "\uE72C";
            toolTip.SetToolTip(btnRefresh, "새로고침");
            btnRefresh.Click += btnRefresh_Click;
            //
            // btnSync
            //
            btnSync.Dock = DockStyle.Right;
            btnSync.BackColor = Color.FromArgb(37, 37, 38);
            btnSync.Font = new Font("Segoe MDL2 Assets", 10F);
            btnSync.Location = new Point(254, 0);
            btnSync.Cursor = Cursors.Hand;
            btnSync.Name = "btnSync";
            btnSync.TextAlign = ContentAlignment.MiddleCenter;
            btnSync.Size = new Size(32, 35);
            btnSync.TabIndex = 3;
            btnSync.Text = "\uE895";
            toolTip.SetToolTip(btnSync, "저장소와 목록 맞추기 (동기화)");
            btnSync.Click += btnSync_Click;
            //
            // splitRight
            //
            splitRight.BackColor = Color.FromArgb(43, 43, 43);
            splitRight.Dock = DockStyle.Fill;
            splitRight.Location = new Point(0, 0);
            splitRight.Name = "splitRight";
            splitRight.Orientation = Orientation.Horizontal;
            //
            // splitRight.Panel1
            //
            splitRight.Panel1.BackColor = Color.FromArgb(30, 30, 30);
            splitRight.Panel1.Controls.Add(gridFiles);
            splitRight.Panel1.Controls.Add(lblCurrentFolder);
            splitRight.Panel1.Controls.Add(pnlTabBar);
            //
            // splitRight.Panel2
            //
            splitRight.Panel2.BackColor = Color.FromArgb(30, 30, 30);
            splitRight.Panel2.Controls.Add(gridQueue);
            splitRight.Panel2.Controls.Add(pnlQueueHeader);
            splitRight.Size = new Size(889, 658);
            splitRight.SplitterDistance = 440;
            splitRight.SplitterWidth = 3;
            splitRight.TabIndex = 0;
            splitRight.TabStop = false;
            //
            // gridFiles
            //
            gridFiles.AllowDrop = true;
            gridFiles.AllowUserToAddRows = false;
            gridFiles.AllowUserToDeleteRows = false;
            gridFiles.AllowUserToResizeRows = false;
            gridFiles.BackgroundColor = Color.FromArgb(30, 30, 30);
            gridFiles.BorderStyle = BorderStyle.None;
            gridFiles.CellBorderStyle = DataGridViewCellBorderStyle.None;
            gridFiles.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
            dataGridViewCellStyle1.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle1.BackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle1.ForeColor = Color.FromArgb(157, 157, 157);
            dataGridViewCellStyle1.Padding = new Padding(8, 0, 0, 0);
            dataGridViewCellStyle1.SelectionBackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle1.SelectionForeColor = Color.FromArgb(157, 157, 157);
            dataGridViewCellStyle1.WrapMode = DataGridViewTriState.False;
            gridFiles.ColumnHeadersDefaultCellStyle = dataGridViewCellStyle1;
            gridFiles.ColumnHeadersHeight = 28;
            gridFiles.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
            gridFiles.Columns.AddRange(new DataGridViewColumn[] { colFileName, colFileSize, colFileType, colUpdatedAt, colUploadedBy });
            dataGridViewCellStyle2.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle2.BackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle2.ForeColor = Color.FromArgb(204, 204, 204);
            dataGridViewCellStyle2.Padding = new Padding(8, 0, 8, 0);
            dataGridViewCellStyle2.SelectionBackColor = Color.FromArgb(4, 57, 94);
            dataGridViewCellStyle2.SelectionForeColor = Color.White;
            dataGridViewCellStyle2.WrapMode = DataGridViewTriState.False;
            gridFiles.DefaultCellStyle = dataGridViewCellStyle2;
            gridFiles.Dock = DockStyle.Fill;
            gridFiles.EnableHeadersVisualStyles = false;
            gridFiles.GridColor = Color.FromArgb(43, 43, 43);
            gridFiles.Location = new Point(0, 61);
            gridFiles.Name = "gridFiles";
            gridFiles.ReadOnly = true;
            gridFiles.RowHeadersVisible = false;
            gridFiles.RowTemplate.Height = 26;
            gridFiles.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridFiles.Size = new Size(889, 379);
            gridFiles.TabIndex = 2;
            gridFiles.Scroll += gridFiles_Scroll;
            gridFiles.DragDrop += Grid_DragDrop;
            gridFiles.DragEnter += Grid_DragEnter;
            //
            // colFileName
            //
            colFileName.AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill;
            colFileName.HeaderText = "파일명";
            colFileName.MinimumWidth = 200;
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
            //
            // colFileType
            //
            colFileType.HeaderText = "형식";
            colFileType.Name = "colFileType";
            colFileType.ReadOnly = true;
            colFileType.Width = 80;
            //
            // colUpdatedAt
            //
            colUpdatedAt.HeaderText = "수정일";
            colUpdatedAt.Name = "colUpdatedAt";
            colUpdatedAt.ReadOnly = true;
            colUpdatedAt.Width = 150;
            //
            // colUploadedBy
            //
            colUploadedBy.HeaderText = "올린 사람";
            colUploadedBy.Name = "colUploadedBy";
            colUploadedBy.ReadOnly = true;
            colUploadedBy.Width = 120;
            //
            // lblCurrentFolder
            //
            lblCurrentFolder.Dock = DockStyle.Top;
            lblCurrentFolder.ForeColor = Color.FromArgb(157, 157, 157);
            lblCurrentFolder.Location = new Point(0, 35);
            lblCurrentFolder.Name = "lblCurrentFolder";
            lblCurrentFolder.Padding = new Padding(12, 0, 0, 0);
            lblCurrentFolder.Size = new Size(889, 26);
            lblCurrentFolder.TabIndex = 1;
            lblCurrentFolder.Text = "왼쪽 탐색기에서 폴더를 선택하세요.";
            lblCurrentFolder.TextAlign = ContentAlignment.MiddleLeft;
            //
            // pnlTabBar
            //
            pnlTabBar.BackColor = Color.FromArgb(37, 37, 38);
            pnlTabBar.Controls.Add(btnUpload);
            pnlTabBar.Controls.Add(lblTab);
            pnlTabBar.Dock = DockStyle.Top;
            pnlTabBar.Location = new Point(0, 0);
            pnlTabBar.Name = "pnlTabBar";
            pnlTabBar.Size = new Size(889, 35);
            pnlTabBar.TabIndex = 0;
            //
            // btnUpload
            //
            btnUpload.Anchor = AnchorStyles.Top | AnchorStyles.Right;
            btnUpload.BackColor = Color.FromArgb(14, 99, 156);
            btnUpload.Cursor = Cursors.Hand;
            btnUpload.FlatAppearance.BorderColor = Color.FromArgb(14, 99, 156);
            btnUpload.FlatAppearance.BorderSize = 0;
            btnUpload.FlatAppearance.MouseDownBackColor = Color.FromArgb(11, 90, 142);
            btnUpload.FlatAppearance.MouseOverBackColor = Color.FromArgb(17, 119, 187);
            btnUpload.FlatStyle = FlatStyle.Flat;
            btnUpload.ForeColor = Color.White;
            btnUpload.Location = new Point(769, 4);
            btnUpload.Name = "btnUpload";
            btnUpload.Size = new Size(110, 27);
            btnUpload.TabIndex = 1;
            btnUpload.Text = "파일 업로드";
            btnUpload.UseVisualStyleBackColor = false;
            btnUpload.Click += btnUpload_Click;
            //
            // lblTab
            //
            lblTab.AutoEllipsis = true;
            lblTab.BackColor = Color.FromArgb(30, 30, 30);
            lblTab.Dock = DockStyle.Left;
            lblTab.ForeColor = Color.White;
            lblTab.Location = new Point(0, 0);
            lblTab.Name = "lblTab";
            lblTab.Padding = new Padding(12, 0, 0, 0);
            lblTab.Size = new Size(170, 35);
            lblTab.TabIndex = 0;
            lblTab.Text = "파일 목록";
            lblTab.TextAlign = ContentAlignment.MiddleLeft;
            //
            // gridQueue
            //
            gridQueue.AllowDrop = true;
            gridQueue.AllowUserToAddRows = false;
            gridQueue.AllowUserToDeleteRows = false;
            gridQueue.AllowUserToResizeRows = false;
            gridQueue.BackgroundColor = Color.FromArgb(30, 30, 30);
            gridQueue.BorderStyle = BorderStyle.None;
            gridQueue.CellBorderStyle = DataGridViewCellBorderStyle.None;
            gridQueue.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
            dataGridViewCellStyle4.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle4.BackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle4.ForeColor = Color.FromArgb(157, 157, 157);
            dataGridViewCellStyle4.Padding = new Padding(8, 0, 0, 0);
            dataGridViewCellStyle4.SelectionBackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle4.SelectionForeColor = Color.FromArgb(157, 157, 157);
            dataGridViewCellStyle4.WrapMode = DataGridViewTriState.False;
            gridQueue.ColumnHeadersDefaultCellStyle = dataGridViewCellStyle4;
            gridQueue.ColumnHeadersHeight = 28;
            gridQueue.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
            gridQueue.Columns.AddRange(new DataGridViewColumn[] { colQueueFile, colQueueTarget, colQueueProgress, colQueueStatus });
            dataGridViewCellStyle5.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle5.BackColor = Color.FromArgb(30, 30, 30);
            dataGridViewCellStyle5.ForeColor = Color.FromArgb(204, 204, 204);
            dataGridViewCellStyle5.Padding = new Padding(8, 0, 8, 0);
            dataGridViewCellStyle5.SelectionBackColor = Color.FromArgb(4, 57, 94);
            dataGridViewCellStyle5.SelectionForeColor = Color.White;
            dataGridViewCellStyle5.WrapMode = DataGridViewTriState.False;
            gridQueue.DefaultCellStyle = dataGridViewCellStyle5;
            gridQueue.Dock = DockStyle.Fill;
            gridQueue.EnableHeadersVisualStyles = false;
            gridQueue.GridColor = Color.FromArgb(43, 43, 43);
            gridQueue.Location = new Point(0, 35);
            gridQueue.Name = "gridQueue";
            gridQueue.ReadOnly = true;
            gridQueue.RowHeadersVisible = false;
            gridQueue.RowTemplate.Height = 26;
            gridQueue.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridQueue.Size = new Size(889, 180);
            gridQueue.TabIndex = 1;
            gridQueue.DragDrop += Grid_DragDrop;
            gridQueue.DragEnter += Grid_DragEnter;
            //
            // colQueueFile
            //
            colQueueFile.AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill;
            colQueueFile.HeaderText = "파일명";
            colQueueFile.MinimumWidth = 200;
            colQueueFile.Name = "colQueueFile";
            colQueueFile.ReadOnly = true;
            //
            // colQueueTarget
            //
            colQueueTarget.HeaderText = "올릴 폴더";
            colQueueTarget.Name = "colQueueTarget";
            colQueueTarget.ReadOnly = true;
            colQueueTarget.Width = 180;
            //
            // colQueueProgress
            //
            dataGridViewCellStyle6.Alignment = DataGridViewContentAlignment.MiddleRight;
            colQueueProgress.DefaultCellStyle = dataGridViewCellStyle6;
            colQueueProgress.HeaderText = "진행률";
            colQueueProgress.Name = "colQueueProgress";
            colQueueProgress.ReadOnly = true;
            colQueueProgress.Width = 80;
            //
            // colQueueStatus
            //
            colQueueStatus.HeaderText = "상태";
            colQueueStatus.Name = "colQueueStatus";
            colQueueStatus.ReadOnly = true;
            colQueueStatus.Width = 140;
            //
            // pnlQueueHeader
            //
            pnlQueueHeader.Controls.Add(btnStartUpload);
            pnlQueueHeader.Controls.Add(lblQueue);
            pnlQueueHeader.Controls.Add(btnClosePanel);
            pnlQueueHeader.Dock = DockStyle.Top;
            pnlQueueHeader.Location = new Point(0, 0);
            pnlQueueHeader.Name = "pnlQueueHeader";
            pnlQueueHeader.Size = new Size(889, 35);
            pnlQueueHeader.TabIndex = 0;
            //
            // lblQueue
            //
            lblQueue.Dock = DockStyle.Fill;
            lblQueue.ForeColor = Color.White;
            lblQueue.Location = new Point(0, 0);
            lblQueue.Name = "lblQueue";
            lblQueue.Padding = new Padding(12, 0, 0, 0);
            lblQueue.Size = new Size(854, 35);
            lblQueue.TabIndex = 0;
            lblQueue.Text = "업로드 대기열  (파일을 여기로 끌어다 놓아도 됩니다)";
            lblQueue.TextAlign = ContentAlignment.MiddleLeft;
            //
            // btnStartUpload
            //
            btnStartUpload.Anchor = AnchorStyles.Top | AnchorStyles.Right;
            btnStartUpload.BackColor = Color.FromArgb(14, 99, 156);
            btnStartUpload.Cursor = Cursors.Hand;
            btnStartUpload.FlatAppearance.BorderColor = Color.FromArgb(14, 99, 156);
            btnStartUpload.FlatAppearance.BorderSize = 0;
            btnStartUpload.FlatAppearance.MouseDownBackColor = Color.FromArgb(11, 90, 142);
            btnStartUpload.FlatAppearance.MouseOverBackColor = Color.FromArgb(17, 119, 187);
            btnStartUpload.FlatStyle = FlatStyle.Flat;
            btnStartUpload.ForeColor = Color.White;
            btnStartUpload.Location = new Point(734, 4);
            btnStartUpload.Name = "btnStartUpload";
            btnStartUpload.Size = new Size(110, 27);
            btnStartUpload.TabIndex = 2;
            btnStartUpload.Text = "업로드 시작";
            btnStartUpload.UseVisualStyleBackColor = false;
            btnStartUpload.Click += btnStartUpload_Click;
            //
            // btnClosePanel
            //
            btnClosePanel.Dock = DockStyle.Right;
            btnClosePanel.BackColor = Color.FromArgb(30, 30, 30);
            btnClosePanel.Font = new Font("Segoe MDL2 Assets", 9F);
            btnClosePanel.Location = new Point(854, 0);
            btnClosePanel.Cursor = Cursors.Hand;
            btnClosePanel.Name = "btnClosePanel";
            btnClosePanel.TextAlign = ContentAlignment.MiddleCenter;
            btnClosePanel.Size = new Size(35, 35);
            btnClosePanel.TabIndex = 1;
            btnClosePanel.Text = "\uE711";
            toolTip.SetToolTip(btnClosePanel, "패널 닫기");
            btnClosePanel.Click += btnQueue_Click;
            //
            // statusStrip
            //
            statusStrip.BackColor = Color.FromArgb(0, 122, 204);
            statusStrip.ForeColor = Color.White;
            statusStrip.Items.AddRange(new ToolStripItem[] { lblStatusUser, lblStatusServer, lblStatus });
            statusStrip.Location = new Point(0, 658);
            statusStrip.Name = "statusStrip";
            statusStrip.RenderMode = ToolStripRenderMode.Professional;
            statusStrip.Size = new Size(1200, 22);
            statusStrip.SizingGrip = false;
            statusStrip.TabIndex = 2;
            //
            // lblStatusUser
            //
            lblStatusUser.Name = "lblStatusUser";
            lblStatusUser.Padding = new Padding(4, 0, 8, 0);
            lblStatusUser.Size = new Size(12, 17);
            //
            // lblStatusServer
            //
            lblStatusServer.Name = "lblStatusServer";
            lblStatusServer.Padding = new Padding(4, 0, 8, 0);
            lblStatusServer.Size = new Size(12, 17);
            //
            // lblStatus
            //
            lblStatus.Name = "lblStatus";
            lblStatus.Size = new Size(1161, 17);
            lblStatus.Spring = true;
            lblStatus.Text = "준비";
            lblStatus.TextAlign = ContentAlignment.MiddleRight;
            //
            // accountMenu
            //
            accountMenu.Items.AddRange(new ToolStripItem[] { menuUserName, menuSeparator, menuLogout });
            accountMenu.Name = "accountMenu";
            accountMenu.ShowImageMargin = false;
            accountMenu.Size = new Size(156, 54);
            //
            // menuUserName
            //
            menuUserName.Enabled = false;
            menuUserName.Name = "menuUserName";
            menuUserName.Size = new Size(155, 22);
            menuUserName.Text = "사용자";
            //
            // menuSeparator
            //
            menuSeparator.Name = "menuSeparator";
            menuSeparator.Size = new Size(152, 6);
            //
            // menuLogout
            //
            menuLogout.Name = "menuLogout";
            menuLogout.Size = new Size(155, 22);
            menuLogout.Text = "로그아웃";
            menuLogout.Click += menuLogout_Click;
            //
            // Form1
            //
            AutoScaleDimensions = new SizeF(7F, 15F);
            AutoScaleMode = AutoScaleMode.Font;
            BackColor = Color.FromArgb(30, 30, 30);
            ClientSize = new Size(1200, 680);
            Controls.Add(splitMain);
            Controls.Add(activityBar);
            Controls.Add(statusStrip);
            ForeColor = Color.FromArgb(204, 204, 204);
            MinimumSize = new Size(800, 500);
            Name = "Form1";
            StartPosition = FormStartPosition.CenterScreen;
            Text = "FTP Updater";
            Load += Form1_Load;
            activityBar.ResumeLayout(false);
            splitMain.Panel1.ResumeLayout(false);
            splitMain.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitMain).EndInit();
            splitMain.ResumeLayout(false);
            pnlExplorerHeader.ResumeLayout(false);
            splitRight.Panel1.ResumeLayout(false);
            splitRight.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitRight).EndInit();
            splitRight.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)gridFiles).EndInit();
            pnlTabBar.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)gridQueue).EndInit();
            pnlQueueHeader.ResumeLayout(false);
            statusStrip.ResumeLayout(false);
            statusStrip.PerformLayout();
            accountMenu.ResumeLayout(false);
            ResumeLayout(false);
            PerformLayout();
        }

        #endregion

        private Panel activityBar;
        private Label btnExplorer;
        private Label btnQueue;
        private Label btnHistory;
        private Label btnAccount;
        private SplitContainer splitMain;
        private TreeView treeFolders;
        private Panel pnlExplorerHeader;
        private Label lblExplorer;
        private Label btnNewFolder;
        private Label btnRefresh;
        private Label btnSync;
        private SplitContainer splitRight;
        private DataGridView gridFiles;
        private DataGridViewTextBoxColumn colFileName;
        private DataGridViewTextBoxColumn colFileSize;
        private DataGridViewTextBoxColumn colFileType;
        private DataGridViewTextBoxColumn colUpdatedAt;
        private DataGridViewTextBoxColumn colUploadedBy;
        private Label lblCurrentFolder;
        private Panel pnlTabBar;
        private Button btnUpload;
        private Label lblTab;
        private DataGridView gridQueue;
        private DataGridViewTextBoxColumn colQueueFile;
        private DataGridViewTextBoxColumn colQueueTarget;
        private DataGridViewTextBoxColumn colQueueProgress;
        private DataGridViewTextBoxColumn colQueueStatus;
        private Panel pnlQueueHeader;
        private Label lblQueue;
        private Label btnClosePanel;
        private Button btnStartUpload;
        private StatusStrip statusStrip;
        private ToolStripStatusLabel lblStatusUser;
        private ToolStripStatusLabel lblStatusServer;
        private ToolStripStatusLabel lblStatus;
        private ContextMenuStrip accountMenu;
        private ToolStripMenuItem menuUserName;
        private ToolStripSeparator menuSeparator;
        private ToolStripMenuItem menuLogout;
        private ToolTip toolTip;
    }
}
