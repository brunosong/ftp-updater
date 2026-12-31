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
            fileIcons = new ImageList(components);
            DataGridViewCellStyle dataGridViewCellStyle1 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle3 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle2 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle4 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle6 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle5 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle7 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle9 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle8 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle10 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle12 = new DataGridViewCellStyle();
            DataGridViewCellStyle dataGridViewCellStyle11 = new DataGridViewCellStyle();
            menuMain = new MenuStrip();
            menuFile = new ToolStripMenuItem();
            menuFileUploadFiles = new ToolStripMenuItem();
            menuFileUploadFolder = new ToolStripMenuItem();
            menuFileSeparator1 = new ToolStripSeparator();
            menuFileLogout = new ToolStripMenuItem();
            menuFileExit = new ToolStripMenuItem();
            menuServer = new ToolStripMenuItem();
            menuServerRefresh = new ToolStripMenuItem();
            menuServerSeparator1 = new ToolStripSeparator();
            menuServerDownload = new ToolStripMenuItem();
            menuServerSeparator2 = new ToolStripSeparator();
            menuServerSync = new ToolStripMenuItem();
            menuServerHistory = new ToolStripMenuItem();
            menuTransfer = new ToolStripMenuItem();
            menuTransferStart = new ToolStripMenuItem();
            menuTransferStop = new ToolStripMenuItem();
            menuTransferSeparator1 = new ToolStripSeparator();
            menuAutoStart = new ToolStripMenuItem();
            menuTransferSeparator2 = new ToolStripSeparator();
            menuTransferRetry = new ToolStripMenuItem();
            menuTransferClearDone = new ToolStripMenuItem();
            menuView = new ToolStripMenuItem();
            menuViewLocal = new ToolStripMenuItem();
            menuViewTransfers = new ToolStripMenuItem();
            menuHelp = new ToolStripMenuItem();
            menuHelpUsage = new ToolStripMenuItem();
            menuHelpAbout = new ToolStripMenuItem();
            toolMain = new ToolStrip();
            tbUploadFiles = new ToolStripButton();
            tbUploadFolder = new ToolStripButton();
            tbDownload = new ToolStripButton();
            tbSeparator1 = new ToolStripSeparator();
            tbStartTransfer = new ToolStripButton();
            tbStopTransfer = new ToolStripButton();
            tbSeparator2 = new ToolStripSeparator();
            tbRefresh = new ToolStripButton();
            tbSync = new ToolStripButton();
            tbHistory = new ToolStripButton();
            tbAccount = new ToolStripDropDownButton();
            tbUploadMode = new ToolStripComboBox();
            tbUploadModeLabel = new ToolStripLabel();
            menuUserName = new ToolStripMenuItem();
            menuAccountSeparator = new ToolStripSeparator();
            menuLogout = new ToolStripMenuItem();
            splitMain = new SplitContainer();
            splitPanes = new SplitContainer();
            splitLocal = new SplitContainer();
            treeLocal = new TreeView();
            gridLocal = new DataGridView();
            colLocalIcon = new DataGridViewImageColumn();
            colLocalName = new DataGridViewTextBoxColumn();
            colLocalSize = new DataGridViewTextBoxColumn();
            colLocalType = new DataGridViewTextBoxColumn();
            colLocalModified = new DataGridViewTextBoxColumn();
            localMenu = new ContextMenuStrip(components);
            menuLocalUpload = new ToolStripMenuItem();
            menuLocalSeparator1 = new ToolStripSeparator();
            menuLocalOpen = new ToolStripMenuItem();
            menuLocalShowInExplorer = new ToolStripMenuItem();
            menuLocalSeparator2 = new ToolStripSeparator();
            menuLocalRefresh = new ToolStripMenuItem();
            pnlLocalAddress = new Panel();
            pnlLocalPathBox = new Panel();
            txtLocalPath = new TextBox();
            pnlLocalPathGap = new Panel();
            btnLocalUp = new Button();
            lblLocalTitle = new Label();
            splitRemote = new SplitContainer();
            treeRemote = new TreeView();
            gridRemote = new DataGridView();
            colRemoteIcon = new DataGridViewImageColumn();
            colRemoteName = new DataGridViewTextBoxColumn();
            colRemoteSize = new DataGridViewTextBoxColumn();
            colRemoteType = new DataGridViewTextBoxColumn();
            colRemoteModified = new DataGridViewTextBoxColumn();
            colRemoteUploadedBy = new DataGridViewTextBoxColumn();
            remoteMenu = new ContextMenuStrip(components);
            menuRemoteDownload = new ToolStripMenuItem();
            menuRemoteSeparator1 = new ToolStripSeparator();
            menuRemoteHistory = new ToolStripMenuItem();
            menuRemoteSeparator3 = new ToolStripSeparator();
            menuRemoteRefresh = new ToolStripMenuItem();
            menuRemoteSeparator4 = new ToolStripSeparator();
            menuRemoteDelete = new ToolStripMenuItem();
            pnlRemoteAddress = new Panel();
            pnlRemotePathBox = new Panel();
            txtRemotePath = new TextBox();
            pnlRemotePathGap = new Panel();
            btnRemoteUp = new Button();
            lblRemoteTitle = new Label();
            tabTransfer = new TabControl();
            tabQueue = new TabPage();
            gridQueue = new DataGridView();
            colQueueDirection = new DataGridViewTextBoxColumn();
            colQueueMode = new DataGridViewTextBoxColumn();
            colQueueLocal = new DataGridViewTextBoxColumn();
            colQueueRemote = new DataGridViewTextBoxColumn();
            colQueueSize = new DataGridViewTextBoxColumn();
            colQueueStatus = new DataGridViewTextBoxColumn();
            queueMenu = new ContextMenuStrip(components);
            menuQueueRemove = new ToolStripMenuItem();
            menuQueueClear = new ToolStripMenuItem();
            tabDone = new TabPage();
            gridDone = new DataGridView();
            colDoneTime = new DataGridViewTextBoxColumn();
            colDoneDirection = new DataGridViewTextBoxColumn();
            colDoneMode = new DataGridViewTextBoxColumn();
            colDoneLocal = new DataGridViewTextBoxColumn();
            colDoneRemote = new DataGridViewTextBoxColumn();
            colDoneSize = new DataGridViewTextBoxColumn();
            colDoneResult = new DataGridViewTextBoxColumn();
            colDoneReason = new DataGridViewTextBoxColumn();
            doneMenu = new ContextMenuStrip(components);
            menuDoneRetry = new ToolStripMenuItem();
            menuDoneClear = new ToolStripMenuItem();
            tabLog = new TabPage();
            listLog = new ListBox();
            statusStrip = new StatusStrip();
            lblStatusUser = new ToolStripStatusLabel();
            lblStatusServer = new ToolStripStatusLabel();
            lblStatus = new ToolStripStatusLabel();
            progressTransfer = new ToolStripProgressBar();
            toolTip = new ToolTip(components);
            menuMain.SuspendLayout();
            toolMain.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitMain).BeginInit();
            splitMain.Panel1.SuspendLayout();
            splitMain.Panel2.SuspendLayout();
            splitMain.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitPanes).BeginInit();
            splitPanes.Panel1.SuspendLayout();
            splitPanes.Panel2.SuspendLayout();
            splitPanes.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitLocal).BeginInit();
            splitLocal.Panel1.SuspendLayout();
            splitLocal.Panel2.SuspendLayout();
            splitLocal.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridLocal).BeginInit();
            localMenu.SuspendLayout();
            pnlLocalAddress.SuspendLayout();
            pnlLocalPathBox.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitRemote).BeginInit();
            splitRemote.Panel1.SuspendLayout();
            splitRemote.Panel2.SuspendLayout();
            splitRemote.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridRemote).BeginInit();
            remoteMenu.SuspendLayout();
            pnlRemoteAddress.SuspendLayout();
            pnlRemotePathBox.SuspendLayout();
            tabTransfer.SuspendLayout();
            tabQueue.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridQueue).BeginInit();
            queueMenu.SuspendLayout();
            tabDone.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridDone).BeginInit();
            doneMenu.SuspendLayout();
            tabLog.SuspendLayout();
            statusStrip.SuspendLayout();
            SuspendLayout();
            // 
            // fileIcons
            // 
            fileIcons.ColorDepth = ColorDepth.Depth32Bit;
            fileIcons.ImageSize = new Size(16, 16);
            fileIcons.TransparentColor = Color.Transparent;
            // 
            // menuMain
            // 
            menuMain.ImageScalingSize = new Size(24, 24);
            menuMain.Items.AddRange(new ToolStripItem[] { menuFile, menuServer, menuTransfer, menuView, menuHelp });
            menuMain.Location = new Point(0, 0);
            menuMain.BackColor = Color.FromArgb(22, 24, 29);
            menuMain.Name = "menuMain";
            menuMain.Size = new Size(1280, 24);
            menuMain.TabIndex = 0;
            // 
            // menuFile
            // 
            menuFile.DropDownItems.AddRange(new ToolStripItem[] { menuFileUploadFiles, menuFileUploadFolder, menuFileSeparator1, menuFileLogout, menuFileExit });
            menuFile.Name = "menuFile";
            menuFile.Size = new Size(57, 20);
            menuFile.Text = "파일(&F)";
            // 
            // menuFileUploadFiles
            // 
            menuFileUploadFiles.Name = "menuFileUploadFiles";
            menuFileUploadFiles.ShortcutKeys = Keys.Control | Keys.U;
            menuFileUploadFiles.Size = new Size(189, 22);
            menuFileUploadFiles.Text = "파일 올리기...";
            menuFileUploadFiles.Click += UploadFiles_Click;
            // 
            // menuFileUploadFolder
            // 
            menuFileUploadFolder.Name = "menuFileUploadFolder";
            menuFileUploadFolder.Size = new Size(189, 22);
            menuFileUploadFolder.Text = "폴더 통째로 올리기...";
            menuFileUploadFolder.Click += UploadFolder_Click;
            // 
            // menuFileSeparator1
            // 
            menuFileSeparator1.Name = "menuFileSeparator1";
            menuFileSeparator1.Size = new Size(186, 6);
            // 
            // menuFileLogout
            // 
            menuFileLogout.Name = "menuFileLogout";
            menuFileLogout.Size = new Size(189, 22);
            menuFileLogout.Text = "로그아웃";
            menuFileLogout.Click += Logout_Click;
            // 
            // menuFileExit
            // 
            menuFileExit.Name = "menuFileExit";
            menuFileExit.Size = new Size(189, 22);
            menuFileExit.Text = "끝내기";
            menuFileExit.Click += Exit_Click;
            // 
            // menuServer
            // 
            menuServer.DropDownItems.AddRange(new ToolStripItem[] { menuServerRefresh, menuServerSeparator1, menuServerDownload, menuServerSeparator2, menuServerSync, menuServerHistory });
            menuServer.Name = "menuServer";
            menuServer.Size = new Size(58, 20);
            menuServer.Text = "서버(&S)";
            // 
            // menuServerRefresh
            // 
            menuServerRefresh.Name = "menuServerRefresh";
            menuServerRefresh.ShortcutKeys = Keys.F5;
            menuServerRefresh.Size = new Size(310, 22);
            menuServerRefresh.Text = "새로고침";
            menuServerRefresh.Click += Refresh_Click;
            // 
            // menuServerSeparator1
            // 
            menuServerSeparator1.Name = "menuServerSeparator1";
            menuServerSeparator1.Size = new Size(307, 6);
            // 
            // menuServerDownload
            // 
            menuServerDownload.Name = "menuServerDownload";
            menuServerDownload.Size = new Size(310, 22);
            menuServerDownload.Text = "내려받기";
            menuServerDownload.Click += Download_Click;
            // 
            // menuServerSeparator2
            // 
            menuServerSeparator2.Name = "menuServerSeparator2";
            menuServerSeparator2.Size = new Size(307, 6);
            // 
            // menuServerSync
            // 
            menuServerSync.Name = "menuServerSync";
            menuServerSync.Size = new Size(310, 22);
            menuServerSync.Text = "폴더 갱신 (저장소에 직접 넣은 파일)";
            menuServerSync.Click += Sync_Click;
            // 
            // menuServerHistory
            // 
            menuServerHistory.Name = "menuServerHistory";
            menuServerHistory.ShortcutKeys = Keys.Control | Keys.H;
            menuServerHistory.Size = new Size(310, 22);
            menuServerHistory.Text = "업로드 기록 보기";
            menuServerHistory.Click += History_Click;
            // 
            // menuTransfer
            // 
            menuTransfer.DropDownItems.AddRange(new ToolStripItem[] { menuTransferStart, menuTransferStop, menuTransferSeparator1, menuAutoStart, menuTransferSeparator2, menuTransferRetry, menuTransferClearDone });
            menuTransfer.Name = "menuTransfer";
            menuTransfer.Size = new Size(57, 20);
            menuTransfer.Text = "전송(&T)";
            // 
            // menuTransferStart
            // 
            menuTransferStart.Name = "menuTransferStart";
            menuTransferStart.Size = new Size(226, 22);
            menuTransferStart.Text = "전송 시작";
            menuTransferStart.Click += StartTransfer_Click;
            // 
            // menuTransferStop
            // 
            menuTransferStop.Enabled = false;
            menuTransferStop.Name = "menuTransferStop";
            menuTransferStop.Size = new Size(226, 22);
            menuTransferStop.Text = "전송 멈춤 (지금 파일까지만)";
            menuTransferStop.Click += StopTransfer_Click;
            // 
            // menuTransferSeparator1
            // 
            menuTransferSeparator1.Name = "menuTransferSeparator1";
            menuTransferSeparator1.Size = new Size(223, 6);
            // 
            // menuAutoStart
            // 
            menuAutoStart.Checked = true;
            menuAutoStart.CheckOnClick = true;
            menuAutoStart.CheckState = CheckState.Checked;
            menuAutoStart.Name = "menuAutoStart";
            menuAutoStart.Size = new Size(226, 22);
            menuAutoStart.Text = "목록에 넣으면 바로 전송";
            // 
            // menuTransferSeparator2
            // 
            menuTransferSeparator2.Name = "menuTransferSeparator2";
            menuTransferSeparator2.Size = new Size(223, 6);
            // 
            // menuTransferRetry
            // 
            menuTransferRetry.Name = "menuTransferRetry";
            menuTransferRetry.Size = new Size(226, 22);
            menuTransferRetry.Text = "실패한 전송 다시 시도";
            menuTransferRetry.Click += RetryFailed_Click;
            // 
            // menuTransferClearDone
            // 
            menuTransferClearDone.Name = "menuTransferClearDone";
            menuTransferClearDone.Size = new Size(226, 22);
            menuTransferClearDone.Text = "끝난 전송 목록 지우기";
            menuTransferClearDone.Click += ClearDone_Click;
            // 
            // menuView
            // 
            menuView.DropDownItems.AddRange(new ToolStripItem[] { menuViewLocal, menuViewTransfers });
            menuView.Name = "menuView";
            menuView.Size = new Size(59, 20);
            menuView.Text = "보기(&V)";
            // 
            // menuViewLocal
            // 
            menuViewLocal.Checked = true;
            menuViewLocal.CheckOnClick = true;
            menuViewLocal.CheckState = CheckState.Checked;
            menuViewLocal.Name = "menuViewLocal";
            menuViewLocal.Size = new Size(121, 22);
            menuViewLocal.Text = "내 PC 창";
            menuViewLocal.CheckedChanged += menuViewLocal_CheckedChanged;
            // 
            // menuViewTransfers
            // 
            menuViewTransfers.Checked = true;
            menuViewTransfers.CheckOnClick = true;
            menuViewTransfers.CheckState = CheckState.Checked;
            menuViewTransfers.Name = "menuViewTransfers";
            menuViewTransfers.Size = new Size(121, 22);
            menuViewTransfers.Text = "전송 창";
            menuViewTransfers.CheckedChanged += menuViewTransfers_CheckedChanged;
            // 
            // menuHelp
            // 
            menuHelp.DropDownItems.AddRange(new ToolStripItem[] { menuHelpUsage, menuHelpAbout });
            menuHelp.Name = "menuHelp";
            menuHelp.Size = new Size(72, 20);
            menuHelp.Text = "도움말(&H)";
            // 
            // menuHelpUsage
            // 
            menuHelpUsage.Name = "menuHelpUsage";
            menuHelpUsage.ShortcutKeys = Keys.F1;
            menuHelpUsage.Size = new Size(150, 22);
            menuHelpUsage.Text = "사용법";
            menuHelpUsage.Click += menuHelpUsage_Click;
            // 
            // menuHelpAbout
            // 
            menuHelpAbout.Name = "menuHelpAbout";
            menuHelpAbout.Size = new Size(150, 22);
            menuHelpAbout.Text = "프로그램 정보";
            menuHelpAbout.Click += menuHelpAbout_Click;
            // 
            // toolMain
            // 
            toolMain.GripStyle = ToolStripGripStyle.Hidden;
            toolMain.ImageScalingSize = new Size(24, 24);
            toolMain.Items.AddRange(new ToolStripItem[] { tbUploadFiles, tbUploadFolder, tbDownload, tbSeparator1, tbStartTransfer, tbStopTransfer, tbSeparator2, tbRefresh, tbSync, tbHistory, tbAccount, tbUploadMode, tbUploadModeLabel });
            toolMain.Location = new Point(0, 24);
            toolMain.BackColor = Color.FromArgb(22, 24, 29);
            toolMain.Name = "toolMain";
            toolMain.Padding = new Padding(10, 4, 10, 4);
            toolMain.Size = new Size(1280, 27);
            toolMain.TabIndex = 1;
            // 
            // tbUploadFiles
            // 
            tbUploadFiles.BackColor = Color.FromArgb(37, 99, 235);
            tbUploadFiles.Font = new Font("맑은 고딕", 10F, FontStyle.Bold);
            tbUploadFiles.ForeColor = Color.White;
            tbUploadFiles.Image = Properties.Resources.ButtonUploadFile;
            tbUploadFiles.ImageScaling = ToolStripItemImageScaling.None;
            tbUploadFiles.Margin = new Padding(0, 2, 6, 2);
            tbUploadFiles.Padding = new Padding(10, 8, 10, 8);
            tbUploadFiles.Name = "tbUploadFiles";
            tbUploadFiles.Text = "파일 올리기";
            tbUploadFiles.TextImageRelation = TextImageRelation.ImageAboveText;
            tbUploadFiles.ToolTipText = "내 PC의 파일을 골라서 지금 보고 있는 서버 폴더에 올립니다. (Ctrl+U)";
            tbUploadFiles.Click += UploadFiles_Click;
            // 
            // tbUploadFolder
            // 
            tbUploadFolder.BackColor = Color.FromArgb(37, 99, 235);
            tbUploadFolder.Font = new Font("맑은 고딕", 10F, FontStyle.Bold);
            tbUploadFolder.ForeColor = Color.White;
            tbUploadFolder.Image = Properties.Resources.ButtonUploadFolder;
            tbUploadFolder.ImageScaling = ToolStripItemImageScaling.None;
            tbUploadFolder.Margin = new Padding(0, 2, 6, 2);
            tbUploadFolder.Padding = new Padding(10, 8, 10, 8);
            tbUploadFolder.Name = "tbUploadFolder";
            tbUploadFolder.Text = "폴더 올리기";
            tbUploadFolder.TextImageRelation = TextImageRelation.ImageAboveText;
            tbUploadFolder.ToolTipText = "내 PC의 폴더를 안의 파일까지 통째로 올립니다.";
            tbUploadFolder.Click += UploadFolder_Click;
            // 
            // tbDownload
            // 
            tbDownload.BackColor = Color.FromArgb(51, 57, 68);
            tbDownload.Font = new Font("맑은 고딕", 10F, FontStyle.Bold);
            tbDownload.ForeColor = Color.White;
            tbDownload.Image = Properties.Resources.ButtonDownload;
            tbDownload.ImageScaling = ToolStripItemImageScaling.None;
            tbDownload.Margin = new Padding(0, 2, 6, 2);
            tbDownload.Padding = new Padding(17, 8, 17, 8);
            tbDownload.Name = "tbDownload";
            tbDownload.Text = "내려받기";
            tbDownload.TextImageRelation = TextImageRelation.ImageAboveText;
            tbDownload.ToolTipText = "서버에서 고른 파일을 내 PC 폴더로 내려받습니다.";
            tbDownload.Click += Download_Click;
            // 
            // tbSeparator1
            // 
            tbSeparator1.Margin = new Padding(4, 0, 8, 0);
            tbSeparator1.Name = "tbSeparator1";
            tbSeparator1.Size = new Size(6, 23);
            // 
            // tbStartTransfer
            // 
            tbStartTransfer.BackColor = Color.FromArgb(22, 130, 84);
            tbStartTransfer.Font = new Font("맑은 고딕", 10F, FontStyle.Bold);
            tbStartTransfer.ForeColor = Color.White;
            tbStartTransfer.Image = Properties.Resources.ButtonStart;
            tbStartTransfer.ImageScaling = ToolStripItemImageScaling.None;
            tbStartTransfer.Margin = new Padding(0, 2, 6, 2);
            tbStartTransfer.Padding = new Padding(17, 8, 17, 8);
            tbStartTransfer.Name = "tbStartTransfer";
            tbStartTransfer.Text = "전송 시작";
            tbStartTransfer.TextImageRelation = TextImageRelation.ImageAboveText;
            tbStartTransfer.ToolTipText = "전송 대기열에 있는 파일을 차례로 보냅니다.";
            tbStartTransfer.Click += StartTransfer_Click;
            // 
            // tbStopTransfer
            // 
            tbStopTransfer.BackColor = Color.FromArgb(51, 57, 68);
            tbStopTransfer.Font = new Font("맑은 고딕", 10F, FontStyle.Bold);
            tbStopTransfer.ForeColor = Color.White;
            tbStopTransfer.Image = Properties.Resources.ButtonStop;
            tbStopTransfer.ImageScaling = ToolStripItemImageScaling.None;
            tbStopTransfer.Margin = new Padding(0, 2, 6, 2);
            tbStopTransfer.Padding = new Padding(32, 8, 32, 8);
            tbStopTransfer.Enabled = false;
            tbStopTransfer.Name = "tbStopTransfer";
            tbStopTransfer.Text = "멈춤";
            tbStopTransfer.TextImageRelation = TextImageRelation.ImageAboveText;
            tbStopTransfer.ToolTipText = "지금 보내는 파일까지만 보내고 멈춥니다.";
            tbStopTransfer.Click += StopTransfer_Click;
            // 
            // tbSeparator2
            // 
            tbSeparator2.Margin = new Padding(4, 0, 8, 0);
            tbSeparator2.Name = "tbSeparator2";
            tbSeparator2.Size = new Size(6, 23);
            // 
            // tbRefresh
            // 
            tbRefresh.Padding = new Padding(8, 8, 8, 8);
            tbRefresh.ForeColor = Color.FromArgb(218, 222, 230);
            tbRefresh.Image = Properties.Resources.IconRefresh;
            tbRefresh.ImageScaling = ToolStripItemImageScaling.None;
            tbRefresh.TextImageRelation = TextImageRelation.ImageAboveText;
            tbRefresh.Name = "tbRefresh";
            tbRefresh.Text = "새로고침";
            tbRefresh.ToolTipText = "내 PC 목록과 서버 목록을 다시 불러옵니다. (F5)";
            tbRefresh.Click += Refresh_Click;
            // 
            // tbSync
            // 
            tbSync.Padding = new Padding(8, 8, 8, 8);
            tbSync.ForeColor = Color.FromArgb(218, 222, 230);
            tbSync.Image = Properties.Resources.IconFolderSync;
            tbSync.ImageScaling = ToolStripItemImageScaling.None;
            tbSync.TextImageRelation = TextImageRelation.ImageAboveText;
            tbSync.Name = "tbSync";
            tbSync.Text = "폴더 갱신";
            tbSync.ToolTipText = "저장소의 지금 폴더를 보고, 목록에 안 보이는 파일과 하위 폴더를 보이게 합니다.";
            tbSync.Click += Sync_Click;
            // 
            // tbHistory
            // 
            tbHistory.Padding = new Padding(8, 8, 8, 8);
            tbHistory.ForeColor = Color.FromArgb(218, 222, 230);
            tbHistory.Image = Properties.Resources.IconHistory;
            tbHistory.ImageScaling = ToolStripItemImageScaling.None;
            tbHistory.TextImageRelation = TextImageRelation.ImageAboveText;
            tbHistory.Name = "tbHistory";
            tbHistory.Text = "업로드 기록";
            tbHistory.ToolTipText = "누가·언제·무엇을·어디에 올렸는지 봅니다. (Ctrl+H)";
            tbHistory.Click += History_Click;
            // 
            // tbAccount
            // 
            tbAccount.Alignment = ToolStripItemAlignment.Right;
            tbAccount.DisplayStyle = ToolStripItemDisplayStyle.Text;
            tbAccount.DropDownItems.AddRange(new ToolStripItem[] { menuUserName, menuAccountSeparator, menuLogout });
            tbAccount.Name = "tbAccount";
            tbAccount.Overflow = ToolStripItemOverflow.Never;
            tbAccount.Size = new Size(56, 20);
            tbAccount.Text = "사용자";
            // 
            // tbUploadMode
            // 
            tbUploadMode.Alignment = ToolStripItemAlignment.Right;
            tbUploadMode.BackColor = Color.FromArgb(43, 48, 57);
            tbUploadMode.DropDownStyle = ComboBoxStyle.DropDownList;
            tbUploadMode.FlatStyle = FlatStyle.Flat;
            tbUploadMode.ForeColor = Color.FromArgb(218, 222, 230);
            tbUploadMode.Name = "tbUploadMode";
            tbUploadMode.Overflow = ToolStripItemOverflow.Never;
            tbUploadMode.Size = new Size(110, 23);
            tbUploadMode.ToolTipText = "올리는 길을 고릅니다. 트랜스코딩으로 올려야 동영상이 변환됩니다. 이미 대기열에 넣은 파일은 바뀌지 않습니다.";
            tbUploadMode.SelectedIndexChanged += tbUploadMode_SelectedIndexChanged;
            // 
            // tbUploadModeLabel
            // 
            tbUploadModeLabel.Alignment = ToolStripItemAlignment.Right;
            tbUploadModeLabel.ForeColor = Color.FromArgb(139, 147, 161);
            tbUploadModeLabel.Name = "tbUploadModeLabel";
            tbUploadModeLabel.Overflow = ToolStripItemOverflow.Never;
            tbUploadModeLabel.Size = new Size(31, 20);
            tbUploadModeLabel.Text = "접속";
            // 
            // menuUserName
            // 
            menuUserName.Enabled = false;
            menuUserName.Name = "menuUserName";
            menuUserName.Size = new Size(122, 22);
            menuUserName.Text = "사용자";
            // 
            // menuAccountSeparator
            // 
            menuAccountSeparator.Name = "menuAccountSeparator";
            menuAccountSeparator.Size = new Size(119, 6);
            // 
            // menuLogout
            // 
            menuLogout.Name = "menuLogout";
            menuLogout.Size = new Size(122, 22);
            menuLogout.Text = "로그아웃";
            menuLogout.Click += Logout_Click;
            // 
            // splitMain
            // 
            splitMain.Dock = DockStyle.Fill;
            splitMain.FixedPanel = FixedPanel.Panel2;
            splitMain.Location = new Point(0, 51);
            splitMain.Margin = new Padding(3, 4, 3, 4);
            splitMain.BackColor = Color.FromArgb(22, 24, 29);
            splitMain.Panel1.Padding = new Padding(12, 6, 12, 0);
            splitMain.Panel2.Padding = new Padding(12, 0, 12, 4);
            splitMain.Name = "splitMain";
            splitMain.Orientation = Orientation.Horizontal;
            // 
            // splitMain.Panel1
            // 
            splitMain.Panel1.Controls.Add(splitPanes);
            // 
            // splitMain.Panel2
            // 
            splitMain.Panel2.Controls.Add(tabTransfer);
            splitMain.Size = new Size(1500, 833);
            splitMain.SplitterDistance = 610;
            splitMain.SplitterWidth = 4;
            splitMain.TabIndex = 2;
            splitMain.TabStop = false;
            // 
            // splitPanes
            // 
            splitPanes.Dock = DockStyle.Fill;
            splitPanes.Location = new Point(0, 0);
            splitPanes.Margin = new Padding(3, 4, 3, 4);
            splitPanes.BackColor = Color.FromArgb(22, 24, 29);
            splitPanes.Name = "splitPanes";
            // 
            // splitPanes.Panel1
            // 
            splitPanes.Panel1.Controls.Add(splitLocal);
            splitPanes.Panel1.Controls.Add(pnlLocalAddress);
            // 
            // splitPanes.Panel2
            // 
            splitPanes.Panel2.Controls.Add(splitRemote);
            splitPanes.Panel2.Controls.Add(pnlRemoteAddress);
            splitPanes.Size = new Size(1476, 604);
            splitPanes.SplitterDistance = 690;
            splitPanes.SplitterWidth = 4;
            splitPanes.TabIndex = 0;
            splitPanes.TabStop = false;
            // 
            // splitLocal
            // 
            splitLocal.Dock = DockStyle.Fill;
            splitLocal.FixedPanel = FixedPanel.Panel1;
            splitLocal.Location = new Point(0, 36);
            splitLocal.Margin = new Padding(3, 5, 3, 5);
            splitLocal.BackColor = Color.FromArgb(22, 24, 29);
            splitLocal.Name = "splitLocal";
            // 
            // splitLocal.Panel1
            // 
            splitLocal.Panel1.Controls.Add(treeLocal);
            // 
            // splitLocal.Panel2
            // 
            splitLocal.Panel2.Controls.Add(gridLocal);
            splitLocal.Size = new Size(690, 552);
            splitLocal.SplitterDistance = 190;
            splitLocal.SplitterWidth = 4;
            splitLocal.TabIndex = 1;
            splitLocal.TabStop = false;
            // 
            // treeLocal
            // 
            treeLocal.BackColor = Color.FromArgb(31, 34, 40);
            treeLocal.BorderStyle = BorderStyle.None;
            treeLocal.Dock = DockStyle.Fill;
            treeLocal.ForeColor = Color.FromArgb(218, 222, 230);
            treeLocal.FullRowSelect = true;
            treeLocal.HideSelection = false;
            treeLocal.ImageIndex = 0;
            treeLocal.ImageList = fileIcons;
            treeLocal.Indent = 18;
            treeLocal.SelectedImageIndex = 0;
            treeLocal.ItemHeight = 26;
            treeLocal.Location = new Point(0, 0);
            treeLocal.Margin = new Padding(3, 5, 3, 5);
            treeLocal.Name = "treeLocal";
            treeLocal.ShowLines = false;
            treeLocal.Size = new Size(619, 191);
            treeLocal.TabIndex = 0;
            treeLocal.BeforeExpand += treeLocal_BeforeExpand;
            treeLocal.AfterSelect += treeLocal_AfterSelect;
            // 
            // gridLocal
            // 
            gridLocal.AllowDrop = true;
            gridLocal.AllowUserToAddRows = false;
            gridLocal.AllowUserToDeleteRows = false;
            gridLocal.AllowUserToResizeRows = false;
            gridLocal.BackgroundColor = Color.FromArgb(31, 34, 40);
            gridLocal.BorderStyle = BorderStyle.None;
            gridLocal.CellBorderStyle = DataGridViewCellBorderStyle.None;
            gridLocal.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
            dataGridViewCellStyle1.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle1.BackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle1.ForeColor = Color.FromArgb(139, 147, 161);
            dataGridViewCellStyle1.Padding = new Padding(8, 0, 0, 0);
            dataGridViewCellStyle1.SelectionBackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle1.SelectionForeColor = Color.FromArgb(139, 147, 161);
            dataGridViewCellStyle1.WrapMode = DataGridViewTriState.False;
            gridLocal.ColumnHeadersDefaultCellStyle = dataGridViewCellStyle1;
            gridLocal.ColumnHeadersHeight = 32;
            gridLocal.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
            gridLocal.Columns.AddRange(new DataGridViewColumn[] { colLocalIcon, colLocalName, colLocalSize, colLocalType, colLocalModified });
            gridLocal.ContextMenuStrip = localMenu;
            dataGridViewCellStyle3.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle3.BackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle3.Font = new Font("맑은 고딕", 9.75F);
            dataGridViewCellStyle3.ForeColor = Color.FromArgb(218, 222, 230);
            dataGridViewCellStyle3.Padding = new Padding(8, 0, 8, 0);
            dataGridViewCellStyle3.SelectionBackColor = Color.FromArgb(38, 66, 110);
            dataGridViewCellStyle3.SelectionForeColor = Color.White;
            dataGridViewCellStyle3.WrapMode = DataGridViewTriState.False;
            gridLocal.DefaultCellStyle = dataGridViewCellStyle3;
            gridLocal.Dock = DockStyle.Fill;
            gridLocal.EnableHeadersVisualStyles = false;
            gridLocal.Location = new Point(0, 0);
            gridLocal.Margin = new Padding(3, 5, 3, 5);
            gridLocal.Name = "gridLocal";
            gridLocal.ReadOnly = true;
            gridLocal.RowHeadersVisible = false;
            gridLocal.RowHeadersWidth = 62;
            gridLocal.RowTemplate.Height = 26;
            gridLocal.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridLocal.Size = new Size(619, 378);
            gridLocal.TabIndex = 0;
            gridLocal.CellDoubleClick += gridLocal_CellDoubleClick;
            gridLocal.CellMouseDown += Grid_CellMouseDown;
            gridLocal.DragDrop += gridLocal_DragDrop;
            gridLocal.DragEnter += gridLocal_DragEnter;
            gridLocal.KeyDown += gridLocal_KeyDown;
            gridLocal.MouseDown += gridLocal_MouseDown;
            gridLocal.MouseMove += gridLocal_MouseMove;
            // 
            // colLocalIcon
            // 
            colLocalIcon.HeaderText = "";
            colLocalIcon.MinimumWidth = 8;
            colLocalIcon.Name = "colLocalIcon";
            colLocalIcon.ReadOnly = true;
            colLocalIcon.Resizable = DataGridViewTriState.False;
            colLocalIcon.Width = 34;
            // 
            // colLocalName
            // 
            colLocalName.AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill;
            colLocalName.HeaderText = "이름";
            colLocalName.MinimumWidth = 120;
            colLocalName.Name = "colLocalName";
            colLocalName.ReadOnly = true;
            colLocalName.SortMode = DataGridViewColumnSortMode.NotSortable;
            // 
            // colLocalSize
            // 
            dataGridViewCellStyle2.Alignment = DataGridViewContentAlignment.MiddleRight;
            colLocalSize.DefaultCellStyle = dataGridViewCellStyle2;
            colLocalSize.HeaderText = "크기";
            colLocalSize.MinimumWidth = 8;
            colLocalSize.Name = "colLocalSize";
            colLocalSize.ReadOnly = true;
            colLocalSize.SortMode = DataGridViewColumnSortMode.NotSortable;
            colLocalSize.Width = 84;
            // 
            // colLocalType
            // 
            colLocalType.HeaderText = "형식";
            colLocalType.MinimumWidth = 8;
            colLocalType.Name = "colLocalType";
            colLocalType.ReadOnly = true;
            colLocalType.SortMode = DataGridViewColumnSortMode.NotSortable;
            colLocalType.Width = 60;
            // 
            // colLocalModified
            // 
            colLocalModified.HeaderText = "수정일";
            colLocalModified.MinimumWidth = 8;
            colLocalModified.Name = "colLocalModified";
            colLocalModified.ReadOnly = true;
            colLocalModified.SortMode = DataGridViewColumnSortMode.NotSortable;
            colLocalModified.Width = 140;
            // 
            // localMenu
            // 
            localMenu.ImageScalingSize = new Size(24, 24);
            localMenu.Items.AddRange(new ToolStripItem[] { menuLocalUpload, menuLocalSeparator1, menuLocalOpen, menuLocalShowInExplorer, menuLocalSeparator2, menuLocalRefresh });
            localMenu.Name = "localMenu";
            localMenu.Size = new Size(216, 104);
            // 
            // menuLocalUpload
            // 
            menuLocalUpload.Font = new Font("맑은 고딕", 9.75F, FontStyle.Bold);
            menuLocalUpload.Name = "menuLocalUpload";
            menuLocalUpload.Size = new Size(215, 22);
            menuLocalUpload.Text = "↑ 서버에 올리기";
            menuLocalUpload.Click += menuLocalUpload_Click;
            // 
            // menuLocalSeparator1
            // 
            menuLocalSeparator1.Name = "menuLocalSeparator1";
            menuLocalSeparator1.Size = new Size(212, 6);
            // 
            // menuLocalOpen
            // 
            menuLocalOpen.Name = "menuLocalOpen";
            menuLocalOpen.Size = new Size(215, 22);
            menuLocalOpen.Text = "열기";
            menuLocalOpen.Click += menuLocalOpen_Click;
            // 
            // menuLocalShowInExplorer
            // 
            menuLocalShowInExplorer.Name = "menuLocalShowInExplorer";
            menuLocalShowInExplorer.Size = new Size(215, 22);
            menuLocalShowInExplorer.Text = "Windows 탐색기에서 보기";
            menuLocalShowInExplorer.Click += menuLocalShowInExplorer_Click;
            // 
            // menuLocalSeparator2
            // 
            menuLocalSeparator2.Name = "menuLocalSeparator2";
            menuLocalSeparator2.Size = new Size(212, 6);
            // 
            // menuLocalRefresh
            // 
            menuLocalRefresh.Name = "menuLocalRefresh";
            menuLocalRefresh.Size = new Size(215, 22);
            menuLocalRefresh.Text = "새로고침";
            menuLocalRefresh.Click += menuLocalRefresh_Click;
            // 
            // pnlLocalAddress
            // 
            pnlLocalAddress.BackColor = Color.FromArgb(31, 34, 40);
            pnlLocalAddress.Controls.Add(pnlLocalPathBox);
            pnlLocalAddress.Controls.Add(pnlLocalPathGap);
            pnlLocalAddress.Controls.Add(btnLocalUp);
            pnlLocalAddress.Controls.Add(lblLocalTitle);
            pnlLocalAddress.Dock = DockStyle.Top;
            pnlLocalAddress.Location = new Point(0, 0);
            pnlLocalAddress.Margin = new Padding(3, 4, 3, 4);
            pnlLocalAddress.Name = "pnlLocalAddress";
            pnlLocalAddress.Padding = new Padding(4, 9, 12, 9);
            pnlLocalAddress.Size = new Size(619, 52);
            pnlLocalAddress.TabIndex = 0;
            // 
            // pnlLocalPathBox
            // 
            pnlLocalPathBox.BackColor = Color.FromArgb(43, 48, 57);
            pnlLocalPathBox.Controls.Add(txtLocalPath);
            pnlLocalPathBox.Dock = DockStyle.Fill;
            pnlLocalPathBox.Location = new Point(164, 9);
            pnlLocalPathBox.Name = "pnlLocalPathBox";
            pnlLocalPathBox.Padding = new Padding(12, 7, 12, 0);
            pnlLocalPathBox.Size = new Size(443, 34);
            pnlLocalPathBox.TabIndex = 2;
            // 
            // pnlLocalPathGap
            // 
            pnlLocalPathGap.Dock = DockStyle.Left;
            pnlLocalPathGap.Location = new Point(156, 9);
            pnlLocalPathGap.Name = "pnlLocalPathGap";
            pnlLocalPathGap.Size = new Size(8, 34);
            pnlLocalPathGap.TabIndex = 3;
            // 
            // txtLocalPath
            // 
            txtLocalPath.Dock = DockStyle.Fill;
            txtLocalPath.Location = new Point(12, 7);
            txtLocalPath.Margin = new Padding(3, 4, 3, 4);
            txtLocalPath.BackColor = Color.FromArgb(43, 48, 57);
            txtLocalPath.BorderStyle = BorderStyle.None;
            txtLocalPath.ForeColor = Color.FromArgb(218, 222, 230);
            txtLocalPath.Name = "txtLocalPath";
            txtLocalPath.Font = new Font("맑은 고딕", 10.5F);
            txtLocalPath.Size = new Size(419, 19);
            txtLocalPath.TabIndex = 0;
            toolTip.SetToolTip(txtLocalPath, "폴더 경로를 입력하고 Enter 를 누르면 그 폴더로 갑니다.");
            txtLocalPath.KeyDown += txtLocalPath_KeyDown;
            // 
            // btnLocalUp
            // 
            btnLocalUp.Dock = DockStyle.Left;
            btnLocalUp.Location = new Point(80, 4);
            btnLocalUp.Margin = new Padding(3, 4, 3, 4);
            btnLocalUp.BackColor = Color.FromArgb(51, 57, 68);
            btnLocalUp.FlatAppearance.BorderColor = Color.FromArgb(51, 57, 68);
            btnLocalUp.FlatAppearance.BorderSize = 0;
            btnLocalUp.FlatAppearance.MouseOverBackColor = Color.FromArgb(66, 73, 86);
            btnLocalUp.FlatStyle = FlatStyle.Flat;
            btnLocalUp.ForeColor = Color.FromArgb(218, 222, 230);
            btnLocalUp.UseVisualStyleBackColor = false;
            btnLocalUp.Name = "btnLocalUp";
            btnLocalUp.Size = new Size(72, 34);
            btnLocalUp.TabIndex = 1;
            btnLocalUp.Text = "↑ 위로";
            toolTip.SetToolTip(btnLocalUp, "상위 폴더로 (Backspace)");
            btnLocalUp.Click += btnLocalUp_Click;
            // 
            // lblLocalTitle
            // 
            lblLocalTitle.Dock = DockStyle.Left;
            lblLocalTitle.Font = new Font("맑은 고딕", 11F, FontStyle.Bold);
            lblLocalTitle.ForeColor = Color.White;
            lblLocalTitle.Location = new Point(0, 4);
            lblLocalTitle.Name = "lblLocalTitle";
            lblLocalTitle.Padding = new Padding(10, 0, 0, 0);
            lblLocalTitle.Size = new Size(80, 28);
            lblLocalTitle.TabIndex = 0;
            lblLocalTitle.Text = "내 PC";
            lblLocalTitle.TextAlign = ContentAlignment.MiddleLeft;
            // 
            // splitRemote
            // 
            splitRemote.Dock = DockStyle.Fill;
            splitRemote.FixedPanel = FixedPanel.Panel1;
            splitRemote.Location = new Point(0, 36);
            splitRemote.Margin = new Padding(3, 5, 3, 5);
            splitRemote.BackColor = Color.FromArgb(22, 24, 29);
            splitRemote.Name = "splitRemote";
            // 
            // splitRemote.Panel1
            // 
            splitRemote.Panel1.Controls.Add(treeRemote);
            // 
            // splitRemote.Panel2
            // 
            splitRemote.Panel2.Controls.Add(gridRemote);
            splitRemote.Size = new Size(782, 552);
            splitRemote.SplitterDistance = 200;
            splitRemote.SplitterWidth = 4;
            splitRemote.TabIndex = 1;
            splitRemote.TabStop = false;
            // 
            // treeRemote
            // 
            treeRemote.AllowDrop = true;
            treeRemote.BackColor = Color.FromArgb(31, 34, 40);
            treeRemote.BorderStyle = BorderStyle.None;
            treeRemote.Dock = DockStyle.Fill;
            treeRemote.ForeColor = Color.FromArgb(218, 222, 230);
            treeRemote.FullRowSelect = true;
            treeRemote.HideSelection = false;
            treeRemote.ImageIndex = 0;
            treeRemote.ImageList = fileIcons;
            treeRemote.Indent = 18;
            treeRemote.SelectedImageIndex = 0;
            treeRemote.ItemHeight = 26;
            treeRemote.Location = new Point(0, 0);
            treeRemote.Margin = new Padding(3, 5, 3, 5);
            treeRemote.Name = "treeRemote";
            treeRemote.ShowLines = false;
            treeRemote.Size = new Size(656, 191);
            treeRemote.TabIndex = 0;
            treeRemote.BeforeExpand += treeRemote_BeforeExpand;
            treeRemote.BeforeSelect += treeRemote_BeforeSelect;
            treeRemote.AfterSelect += treeRemote_AfterSelect;
            treeRemote.DragDrop += treeRemote_DragDrop;
            treeRemote.DragEnter += Remote_DragEnter;
            // 
            // gridRemote
            // 
            gridRemote.AllowDrop = true;
            gridRemote.AllowUserToAddRows = false;
            gridRemote.AllowUserToDeleteRows = false;
            gridRemote.AllowUserToResizeRows = false;
            gridRemote.BackgroundColor = Color.FromArgb(31, 34, 40);
            gridRemote.BorderStyle = BorderStyle.None;
            gridRemote.CellBorderStyle = DataGridViewCellBorderStyle.None;
            gridRemote.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
            dataGridViewCellStyle4.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle4.BackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle4.ForeColor = Color.FromArgb(139, 147, 161);
            dataGridViewCellStyle4.Padding = new Padding(8, 0, 0, 0);
            dataGridViewCellStyle4.SelectionBackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle4.SelectionForeColor = Color.FromArgb(139, 147, 161);
            dataGridViewCellStyle4.WrapMode = DataGridViewTriState.False;
            gridRemote.ColumnHeadersDefaultCellStyle = dataGridViewCellStyle4;
            gridRemote.ColumnHeadersHeight = 32;
            gridRemote.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
            gridRemote.Columns.AddRange(new DataGridViewColumn[] { colRemoteIcon, colRemoteName, colRemoteSize, colRemoteType, colRemoteModified, colRemoteUploadedBy });
            gridRemote.ContextMenuStrip = remoteMenu;
            dataGridViewCellStyle6.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle6.BackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle6.Font = new Font("맑은 고딕", 9.75F);
            dataGridViewCellStyle6.ForeColor = Color.FromArgb(218, 222, 230);
            dataGridViewCellStyle6.Padding = new Padding(8, 0, 8, 0);
            dataGridViewCellStyle6.SelectionBackColor = Color.FromArgb(38, 66, 110);
            dataGridViewCellStyle6.SelectionForeColor = Color.White;
            dataGridViewCellStyle6.WrapMode = DataGridViewTriState.False;
            gridRemote.DefaultCellStyle = dataGridViewCellStyle6;
            gridRemote.Dock = DockStyle.Fill;
            gridRemote.EnableHeadersVisualStyles = false;
            gridRemote.Location = new Point(0, 0);
            gridRemote.Margin = new Padding(3, 5, 3, 5);
            gridRemote.Name = "gridRemote";
            gridRemote.ReadOnly = true;
            gridRemote.RowHeadersVisible = false;
            gridRemote.RowHeadersWidth = 62;
            gridRemote.RowTemplate.Height = 26;
            gridRemote.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridRemote.Size = new Size(656, 378);
            gridRemote.TabIndex = 0;
            gridRemote.CellDoubleClick += gridRemote_CellDoubleClick;
            gridRemote.CellMouseDown += Grid_CellMouseDown;
            gridRemote.Scroll += gridRemote_Scroll;
            gridRemote.DragDrop += gridRemote_DragDrop;
            gridRemote.DragEnter += Remote_DragEnter;
            gridRemote.KeyDown += gridRemote_KeyDown;
            gridRemote.MouseDown += gridRemote_MouseDown;
            gridRemote.MouseMove += gridRemote_MouseMove;
            // 
            // colRemoteIcon
            // 
            colRemoteIcon.HeaderText = "";
            colRemoteIcon.MinimumWidth = 8;
            colRemoteIcon.Name = "colRemoteIcon";
            colRemoteIcon.ReadOnly = true;
            colRemoteIcon.Resizable = DataGridViewTriState.False;
            colRemoteIcon.Width = 34;
            // 
            // colRemoteName
            // 
            colRemoteName.AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill;
            colRemoteName.HeaderText = "이름";
            colRemoteName.MinimumWidth = 120;
            colRemoteName.Name = "colRemoteName";
            colRemoteName.ReadOnly = true;
            colRemoteName.SortMode = DataGridViewColumnSortMode.NotSortable;
            // 
            // colRemoteSize
            // 
            dataGridViewCellStyle5.Alignment = DataGridViewContentAlignment.MiddleRight;
            colRemoteSize.DefaultCellStyle = dataGridViewCellStyle5;
            colRemoteSize.HeaderText = "크기";
            colRemoteSize.MinimumWidth = 8;
            colRemoteSize.Name = "colRemoteSize";
            colRemoteSize.ReadOnly = true;
            colRemoteSize.SortMode = DataGridViewColumnSortMode.NotSortable;
            colRemoteSize.Width = 84;
            // 
            // colRemoteType
            // 
            colRemoteType.HeaderText = "형식";
            colRemoteType.MinimumWidth = 8;
            colRemoteType.Name = "colRemoteType";
            colRemoteType.ReadOnly = true;
            colRemoteType.SortMode = DataGridViewColumnSortMode.NotSortable;
            colRemoteType.Width = 60;
            // 
            // colRemoteModified
            // 
            colRemoteModified.HeaderText = "수정일";
            colRemoteModified.MinimumWidth = 8;
            colRemoteModified.Name = "colRemoteModified";
            colRemoteModified.ReadOnly = true;
            colRemoteModified.SortMode = DataGridViewColumnSortMode.NotSortable;
            colRemoteModified.Width = 158;
            // 
            // colRemoteUploadedBy
            // 
            colRemoteUploadedBy.HeaderText = "올린 사람";
            colRemoteUploadedBy.MinimumWidth = 8;
            colRemoteUploadedBy.Name = "colRemoteUploadedBy";
            colRemoteUploadedBy.ReadOnly = true;
            colRemoteUploadedBy.SortMode = DataGridViewColumnSortMode.NotSortable;
            colRemoteUploadedBy.Width = 120;
            // 
            // remoteMenu
            // 
            remoteMenu.ImageScalingSize = new Size(24, 24);
            remoteMenu.Items.AddRange(new ToolStripItem[] { menuRemoteDownload, menuRemoteSeparator1, menuRemoteHistory, menuRemoteSeparator3, menuRemoteRefresh, menuRemoteSeparator4, menuRemoteDelete });
            remoteMenu.Name = "remoteMenu";
            remoteMenu.Size = new Size(223, 154);
            // 
            // menuRemoteDownload
            // 
            menuRemoteDownload.Font = new Font("맑은 고딕", 9.75F, FontStyle.Bold);
            menuRemoteDownload.Name = "menuRemoteDownload";
            menuRemoteDownload.Size = new Size(222, 22);
            menuRemoteDownload.Text = "↓ 내 PC로 내려받기";
            menuRemoteDownload.Click += Download_Click;
            // 
            // menuRemoteSeparator1
            // 
            menuRemoteSeparator1.Name = "menuRemoteSeparator1";
            menuRemoteSeparator1.Size = new Size(219, 6);
            // 
            // menuRemoteHistory
            // 
            menuRemoteHistory.Name = "menuRemoteHistory";
            menuRemoteHistory.Size = new Size(222, 22);
            menuRemoteHistory.Text = "이 파일의 업로드 기록 보기";
            menuRemoteHistory.Click += menuRemoteHistory_Click;
            // 
            // menuRemoteSeparator3
            // 
            menuRemoteSeparator3.Name = "menuRemoteSeparator3";
            menuRemoteSeparator3.Size = new Size(219, 6);
            // 
            // menuRemoteRefresh
            // 
            menuRemoteRefresh.Name = "menuRemoteRefresh";
            menuRemoteRefresh.Size = new Size(222, 22);
            menuRemoteRefresh.Text = "새로고침";
            menuRemoteRefresh.Click += Refresh_Click;
            // 
            // menuRemoteSeparator4
            // 
            menuRemoteSeparator4.Name = "menuRemoteSeparator4";
            menuRemoteSeparator4.Size = new Size(219, 6);
            // 
            // menuRemoteDelete
            // 
            menuRemoteDelete.Name = "menuRemoteDelete";
            menuRemoteDelete.Size = new Size(222, 22);
            menuRemoteDelete.Text = "삭제...";
            menuRemoteDelete.Click += Delete_Click;
            // 
            // pnlRemoteAddress
            // 
            pnlRemoteAddress.BackColor = Color.FromArgb(31, 34, 40);
            pnlRemoteAddress.Controls.Add(pnlRemotePathBox);
            pnlRemoteAddress.Controls.Add(pnlRemotePathGap);
            pnlRemoteAddress.Controls.Add(btnRemoteUp);
            pnlRemoteAddress.Controls.Add(lblRemoteTitle);
            pnlRemoteAddress.Dock = DockStyle.Top;
            pnlRemoteAddress.Location = new Point(0, 0);
            pnlRemoteAddress.Margin = new Padding(3, 4, 3, 4);
            pnlRemoteAddress.Name = "pnlRemoteAddress";
            pnlRemoteAddress.Padding = new Padding(4, 9, 12, 9);
            pnlRemoteAddress.Size = new Size(656, 52);
            pnlRemoteAddress.TabIndex = 0;
            // 
            // pnlRemotePathBox
            // 
            pnlRemotePathBox.BackColor = Color.FromArgb(43, 48, 57);
            pnlRemotePathBox.Controls.Add(txtRemotePath);
            pnlRemotePathBox.Dock = DockStyle.Fill;
            pnlRemotePathBox.Location = new Point(164, 9);
            pnlRemotePathBox.Name = "pnlRemotePathBox";
            pnlRemotePathBox.Padding = new Padding(12, 7, 12, 0);
            pnlRemotePathBox.Size = new Size(480, 34);
            pnlRemotePathBox.TabIndex = 2;
            // 
            // pnlRemotePathGap
            // 
            pnlRemotePathGap.Dock = DockStyle.Left;
            pnlRemotePathGap.Location = new Point(156, 9);
            pnlRemotePathGap.Name = "pnlRemotePathGap";
            pnlRemotePathGap.Size = new Size(8, 34);
            pnlRemotePathGap.TabIndex = 3;
            // 
            // txtRemotePath
            // 
            txtRemotePath.Dock = DockStyle.Fill;
            txtRemotePath.Location = new Point(12, 7);
            txtRemotePath.Margin = new Padding(3, 4, 3, 4);
            txtRemotePath.BackColor = Color.FromArgb(43, 48, 57);
            txtRemotePath.BorderStyle = BorderStyle.None;
            txtRemotePath.ForeColor = Color.FromArgb(218, 222, 230);
            txtRemotePath.Name = "txtRemotePath";
            txtRemotePath.ReadOnly = true;
            txtRemotePath.Font = new Font("맑은 고딕", 10.5F);
            txtRemotePath.Size = new Size(456, 19);
            txtRemotePath.TabIndex = 0;
            txtRemotePath.Text = "/";
            // 
            // btnRemoteUp
            // 
            btnRemoteUp.Dock = DockStyle.Left;
            btnRemoteUp.Location = new Point(80, 4);
            btnRemoteUp.Margin = new Padding(3, 4, 3, 4);
            btnRemoteUp.BackColor = Color.FromArgb(51, 57, 68);
            btnRemoteUp.FlatAppearance.BorderColor = Color.FromArgb(51, 57, 68);
            btnRemoteUp.FlatAppearance.BorderSize = 0;
            btnRemoteUp.FlatAppearance.MouseOverBackColor = Color.FromArgb(66, 73, 86);
            btnRemoteUp.FlatStyle = FlatStyle.Flat;
            btnRemoteUp.ForeColor = Color.FromArgb(218, 222, 230);
            btnRemoteUp.UseVisualStyleBackColor = false;
            btnRemoteUp.Name = "btnRemoteUp";
            btnRemoteUp.Size = new Size(72, 34);
            btnRemoteUp.TabIndex = 1;
            btnRemoteUp.Text = "↑ 위로";
            toolTip.SetToolTip(btnRemoteUp, "상위 폴더로 (Backspace)");
            btnRemoteUp.Click += btnRemoteUp_Click;
            // 
            // lblRemoteTitle
            // 
            lblRemoteTitle.Dock = DockStyle.Left;
            lblRemoteTitle.Font = new Font("맑은 고딕", 11F, FontStyle.Bold);
            lblRemoteTitle.ForeColor = Color.White;
            lblRemoteTitle.Location = new Point(0, 4);
            lblRemoteTitle.Name = "lblRemoteTitle";
            lblRemoteTitle.Padding = new Padding(10, 0, 0, 0);
            lblRemoteTitle.Size = new Size(80, 28);
            lblRemoteTitle.TabIndex = 0;
            lblRemoteTitle.Text = "서버";
            lblRemoteTitle.TextAlign = ContentAlignment.MiddleLeft;
            // 
            // tabTransfer
            // 
            tabTransfer.Controls.Add(tabQueue);
            tabTransfer.Controls.Add(tabDone);
            tabTransfer.Controls.Add(tabLog);
            tabTransfer.Dock = DockStyle.Fill;
            tabTransfer.Location = new Point(0, 0);
            tabTransfer.Margin = new Padding(3, 4, 3, 4);
            tabTransfer.Padding = new Point(16, 6);
            tabTransfer.Name = "tabTransfer";
            tabTransfer.SelectedIndex = 0;
            tabTransfer.Size = new Size(1280, 218);
            tabTransfer.TabIndex = 0;
            // 
            // tabQueue
            // 
            tabQueue.Controls.Add(gridQueue);
            tabQueue.Location = new Point(4, 26);
            tabQueue.Margin = new Padding(3, 4, 3, 4);
            tabQueue.BackColor = Color.FromArgb(31, 34, 40);
            tabQueue.Name = "tabQueue";
            tabQueue.Size = new Size(1272, 188);
            tabQueue.TabIndex = 0;
            tabQueue.Text = "전송 대기열 (0)";
            // 
            // gridQueue
            // 
            gridQueue.AllowDrop = true;
            gridQueue.AllowUserToAddRows = false;
            gridQueue.AllowUserToDeleteRows = false;
            gridQueue.AllowUserToResizeRows = false;
            gridQueue.BackgroundColor = Color.FromArgb(31, 34, 40);
            gridQueue.BorderStyle = BorderStyle.None;
            gridQueue.CellBorderStyle = DataGridViewCellBorderStyle.SingleHorizontal;
            gridQueue.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
            dataGridViewCellStyle7.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle7.BackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle7.ForeColor = Color.FromArgb(139, 147, 161);
            dataGridViewCellStyle7.Padding = new Padding(8, 0, 0, 0);
            dataGridViewCellStyle7.SelectionBackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle7.SelectionForeColor = Color.FromArgb(139, 147, 161);
            dataGridViewCellStyle7.WrapMode = DataGridViewTriState.False;
            gridQueue.ColumnHeadersDefaultCellStyle = dataGridViewCellStyle7;
            gridQueue.ColumnHeadersHeight = 32;
            gridQueue.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
            gridQueue.Columns.AddRange(new DataGridViewColumn[] { colQueueDirection, colQueueMode, colQueueLocal, colQueueRemote, colQueueSize, colQueueStatus });
            gridQueue.ContextMenuStrip = queueMenu;
            dataGridViewCellStyle9.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle9.BackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle9.Font = new Font("맑은 고딕", 9.75F);
            dataGridViewCellStyle9.ForeColor = Color.FromArgb(218, 222, 230);
            dataGridViewCellStyle9.Padding = new Padding(8, 0, 8, 0);
            dataGridViewCellStyle9.SelectionBackColor = Color.FromArgb(38, 66, 110);
            dataGridViewCellStyle9.SelectionForeColor = Color.White;
            dataGridViewCellStyle9.WrapMode = DataGridViewTriState.False;
            gridQueue.DefaultCellStyle = dataGridViewCellStyle9;
            gridQueue.Dock = DockStyle.Fill;
            gridQueue.EnableHeadersVisualStyles = false;
            gridQueue.GridColor = Color.FromArgb(40, 44, 52);
            gridQueue.Location = new Point(0, 0);
            gridQueue.Margin = new Padding(3, 4, 3, 4);
            gridQueue.Name = "gridQueue";
            gridQueue.ReadOnly = true;
            gridQueue.RowHeadersVisible = false;
            gridQueue.RowHeadersWidth = 62;
            gridQueue.RowTemplate.Height = 28;
            gridQueue.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridQueue.Size = new Size(1272, 188);
            gridQueue.TabIndex = 0;
            gridQueue.CellMouseDown += Grid_CellMouseDown;
            gridQueue.DragDrop += gridQueue_DragDrop;
            gridQueue.DragEnter += Remote_DragEnter;
            // 
            // colQueueDirection
            // 
            colQueueDirection.HeaderText = "방향";
            colQueueDirection.MinimumWidth = 8;
            colQueueDirection.Name = "colQueueDirection";
            colQueueDirection.ReadOnly = true;
            colQueueDirection.SortMode = DataGridViewColumnSortMode.NotSortable;
            colQueueDirection.Width = 80;
            // 
            // colQueueMode
            // 
            colQueueMode.HeaderText = "접속";
            colQueueMode.MinimumWidth = 8;
            colQueueMode.Name = "colQueueMode";
            colQueueMode.ReadOnly = true;
            colQueueMode.SortMode = DataGridViewColumnSortMode.NotSortable;
            colQueueMode.Width = 90;
            // 
            // colQueueLocal
            // 
            colQueueLocal.AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill;
            colQueueLocal.HeaderText = "내 PC 파일";
            colQueueLocal.MinimumWidth = 200;
            colQueueLocal.Name = "colQueueLocal";
            colQueueLocal.ReadOnly = true;
            colQueueLocal.SortMode = DataGridViewColumnSortMode.NotSortable;
            // 
            // colQueueRemote
            // 
            colQueueRemote.HeaderText = "서버 폴더";
            colQueueRemote.MinimumWidth = 8;
            colQueueRemote.Name = "colQueueRemote";
            colQueueRemote.ReadOnly = true;
            colQueueRemote.SortMode = DataGridViewColumnSortMode.NotSortable;
            colQueueRemote.Width = 220;
            // 
            // colQueueSize
            // 
            dataGridViewCellStyle8.Alignment = DataGridViewContentAlignment.MiddleRight;
            colQueueSize.DefaultCellStyle = dataGridViewCellStyle8;
            colQueueSize.HeaderText = "크기";
            colQueueSize.MinimumWidth = 8;
            colQueueSize.Name = "colQueueSize";
            colQueueSize.ReadOnly = true;
            colQueueSize.SortMode = DataGridViewColumnSortMode.NotSortable;
            colQueueSize.Width = 90;
            // 
            // colQueueStatus
            // 
            colQueueStatus.HeaderText = "상태";
            colQueueStatus.MinimumWidth = 8;
            colQueueStatus.Name = "colQueueStatus";
            colQueueStatus.ReadOnly = true;
            colQueueStatus.SortMode = DataGridViewColumnSortMode.NotSortable;
            colQueueStatus.Width = 140;
            // 
            // queueMenu
            // 
            queueMenu.ImageScalingSize = new Size(24, 24);
            queueMenu.Items.AddRange(new ToolStripItem[] { menuQueueRemove, menuQueueClear });
            queueMenu.Name = "queueMenu";
            queueMenu.Size = new Size(231, 48);
            // 
            // menuQueueRemove
            // 
            menuQueueRemove.Name = "menuQueueRemove";
            menuQueueRemove.Size = new Size(230, 22);
            menuQueueRemove.Text = "고른 파일을 대기열에서 빼기";
            menuQueueRemove.Click += menuQueueRemove_Click;
            // 
            // menuQueueClear
            // 
            menuQueueClear.Name = "menuQueueClear";
            menuQueueClear.Size = new Size(230, 22);
            menuQueueClear.Text = "대기 중인 파일 모두 빼기";
            menuQueueClear.Click += menuQueueClear_Click;
            // 
            // tabDone
            // 
            tabDone.Controls.Add(gridDone);
            tabDone.Location = new Point(4, 26);
            tabDone.Margin = new Padding(3, 4, 3, 4);
            tabDone.BackColor = Color.FromArgb(31, 34, 40);
            tabDone.Name = "tabDone";
            tabDone.Size = new Size(1272, 188);
            tabDone.TabIndex = 1;
            tabDone.Text = "끝난 전송";
            // 
            // gridDone
            // 
            gridDone.AllowUserToAddRows = false;
            gridDone.AllowUserToDeleteRows = false;
            gridDone.AllowUserToResizeRows = false;
            gridDone.BackgroundColor = Color.FromArgb(31, 34, 40);
            gridDone.BorderStyle = BorderStyle.None;
            gridDone.CellBorderStyle = DataGridViewCellBorderStyle.SingleHorizontal;
            gridDone.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
            dataGridViewCellStyle10.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle10.BackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle10.ForeColor = Color.FromArgb(139, 147, 161);
            dataGridViewCellStyle10.Padding = new Padding(8, 0, 0, 0);
            dataGridViewCellStyle10.SelectionBackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle10.SelectionForeColor = Color.FromArgb(139, 147, 161);
            dataGridViewCellStyle10.WrapMode = DataGridViewTriState.False;
            gridDone.ColumnHeadersDefaultCellStyle = dataGridViewCellStyle10;
            gridDone.ColumnHeadersHeight = 32;
            gridDone.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
            gridDone.Columns.AddRange(new DataGridViewColumn[] { colDoneTime, colDoneDirection, colDoneMode, colDoneLocal, colDoneRemote, colDoneSize, colDoneResult, colDoneReason });
            gridDone.ContextMenuStrip = doneMenu;
            dataGridViewCellStyle12.Alignment = DataGridViewContentAlignment.MiddleLeft;
            dataGridViewCellStyle12.BackColor = Color.FromArgb(31, 34, 40);
            dataGridViewCellStyle12.Font = new Font("맑은 고딕", 9.75F);
            dataGridViewCellStyle12.ForeColor = Color.FromArgb(218, 222, 230);
            dataGridViewCellStyle12.Padding = new Padding(8, 0, 8, 0);
            dataGridViewCellStyle12.SelectionBackColor = Color.FromArgb(38, 66, 110);
            dataGridViewCellStyle12.SelectionForeColor = Color.White;
            dataGridViewCellStyle12.WrapMode = DataGridViewTriState.False;
            gridDone.DefaultCellStyle = dataGridViewCellStyle12;
            gridDone.Dock = DockStyle.Fill;
            gridDone.EnableHeadersVisualStyles = false;
            gridDone.GridColor = Color.FromArgb(40, 44, 52);
            gridDone.Location = new Point(0, 0);
            gridDone.Margin = new Padding(3, 4, 3, 4);
            gridDone.Name = "gridDone";
            gridDone.ReadOnly = true;
            gridDone.RowHeadersVisible = false;
            gridDone.RowHeadersWidth = 62;
            gridDone.RowTemplate.Height = 28;
            gridDone.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridDone.Size = new Size(1272, 188);
            gridDone.TabIndex = 0;
            gridDone.CellMouseDown += Grid_CellMouseDown;
            // 
            // colDoneTime
            // 
            colDoneTime.HeaderText = "시각";
            colDoneTime.MinimumWidth = 8;
            colDoneTime.Name = "colDoneTime";
            colDoneTime.ReadOnly = true;
            colDoneTime.SortMode = DataGridViewColumnSortMode.NotSortable;
            colDoneTime.Width = 140;
            // 
            // colDoneDirection
            // 
            colDoneDirection.HeaderText = "방향";
            colDoneDirection.MinimumWidth = 8;
            colDoneDirection.Name = "colDoneDirection";
            colDoneDirection.ReadOnly = true;
            colDoneDirection.SortMode = DataGridViewColumnSortMode.NotSortable;
            colDoneDirection.Width = 80;
            // 
            // colDoneMode
            // 
            colDoneMode.HeaderText = "접속";
            colDoneMode.MinimumWidth = 8;
            colDoneMode.Name = "colDoneMode";
            colDoneMode.ReadOnly = true;
            colDoneMode.SortMode = DataGridViewColumnSortMode.NotSortable;
            colDoneMode.Width = 90;
            // 
            // colDoneLocal
            // 
            colDoneLocal.AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill;
            colDoneLocal.HeaderText = "내 PC 파일";
            colDoneLocal.MinimumWidth = 200;
            colDoneLocal.Name = "colDoneLocal";
            colDoneLocal.ReadOnly = true;
            colDoneLocal.SortMode = DataGridViewColumnSortMode.NotSortable;
            // 
            // colDoneRemote
            // 
            colDoneRemote.HeaderText = "서버 폴더";
            colDoneRemote.MinimumWidth = 8;
            colDoneRemote.Name = "colDoneRemote";
            colDoneRemote.ReadOnly = true;
            colDoneRemote.SortMode = DataGridViewColumnSortMode.NotSortable;
            colDoneRemote.Width = 200;
            // 
            // colDoneSize
            // 
            dataGridViewCellStyle11.Alignment = DataGridViewContentAlignment.MiddleRight;
            colDoneSize.DefaultCellStyle = dataGridViewCellStyle11;
            colDoneSize.HeaderText = "크기";
            colDoneSize.MinimumWidth = 8;
            colDoneSize.Name = "colDoneSize";
            colDoneSize.ReadOnly = true;
            colDoneSize.SortMode = DataGridViewColumnSortMode.NotSortable;
            colDoneSize.Width = 90;
            // 
            // colDoneResult
            // 
            colDoneResult.HeaderText = "결과";
            colDoneResult.MinimumWidth = 8;
            colDoneResult.Name = "colDoneResult";
            colDoneResult.ReadOnly = true;
            colDoneResult.SortMode = DataGridViewColumnSortMode.NotSortable;
            colDoneResult.Width = 130;
            // 
            // colDoneReason
            // 
            colDoneReason.HeaderText = "실패 이유";
            colDoneReason.MinimumWidth = 8;
            colDoneReason.Name = "colDoneReason";
            colDoneReason.ReadOnly = true;
            colDoneReason.SortMode = DataGridViewColumnSortMode.NotSortable;
            colDoneReason.Width = 260;
            // 
            // doneMenu
            // 
            doneMenu.ImageScalingSize = new Size(24, 24);
            doneMenu.Items.AddRange(new ToolStripItem[] { menuDoneRetry, menuDoneClear });
            doneMenu.Name = "doneMenu";
            doneMenu.Size = new Size(195, 48);
            // 
            // menuDoneRetry
            // 
            menuDoneRetry.Name = "menuDoneRetry";
            menuDoneRetry.Size = new Size(194, 22);
            menuDoneRetry.Text = "실패한 전송 다시 시도";
            menuDoneRetry.Click += RetryFailed_Click;
            // 
            // menuDoneClear
            // 
            menuDoneClear.Name = "menuDoneClear";
            menuDoneClear.Size = new Size(194, 22);
            menuDoneClear.Text = "목록 지우기";
            menuDoneClear.Click += ClearDone_Click;
            // 
            // tabLog
            // 
            tabLog.Controls.Add(listLog);
            tabLog.Location = new Point(4, 26);
            tabLog.Margin = new Padding(3, 4, 3, 4);
            tabLog.BackColor = Color.FromArgb(31, 34, 40);
            tabLog.Name = "tabLog";
            tabLog.Size = new Size(1272, 188);
            tabLog.TabIndex = 2;
            tabLog.Text = "작업 메시지";
            // 
            // listLog
            // 
            listLog.BackColor = Color.FromArgb(31, 34, 40);
            listLog.BorderStyle = BorderStyle.None;
            listLog.Dock = DockStyle.Fill;
            listLog.ForeColor = Color.FromArgb(218, 222, 230);
            listLog.HorizontalScrollbar = true;
            listLog.IntegralHeight = false;
            listLog.Location = new Point(0, 0);
            listLog.Margin = new Padding(3, 4, 3, 4);
            listLog.Name = "listLog";
            listLog.Size = new Size(1272, 188);
            listLog.TabIndex = 0;
            // 
            // statusStrip
            // 
            statusStrip.BackColor = Color.FromArgb(22, 24, 29);
            statusStrip.ForeColor = Color.FromArgb(139, 147, 161);
            statusStrip.ImageScalingSize = new Size(24, 24);
            statusStrip.Items.AddRange(new ToolStripItem[] { lblStatusUser, lblStatusServer, lblStatus, progressTransfer });
            statusStrip.Location = new Point(0, 884);
            statusStrip.Name = "statusStrip";
            statusStrip.RenderMode = ToolStripRenderMode.Professional;
            statusStrip.Size = new Size(1280, 22);
            statusStrip.SizingGrip = false;
            statusStrip.TabIndex = 3;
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
            lblStatus.Size = new Size(1241, 17);
            lblStatus.Spring = true;
            lblStatus.Text = "준비";
            lblStatus.TextAlign = ContentAlignment.MiddleRight;
            // 
            // progressTransfer
            // 
            progressTransfer.Name = "progressTransfer";
            progressTransfer.Size = new Size(160, 16);
            progressTransfer.Visible = false;
            // 
            // Form1
            // 
            AutoScaleDimensions = new SizeF(7F, 17F);
            AutoScaleMode = AutoScaleMode.Font;
            BackColor = Color.FromArgb(22, 24, 29);
            ClientSize = new Size(1500, 906);
            Controls.Add(splitMain);
            Controls.Add(statusStrip);
            Controls.Add(toolMain);
            Controls.Add(menuMain);
            ForeColor = Color.FromArgb(218, 222, 230);
            MainMenuStrip = menuMain;
            Margin = new Padding(3, 4, 3, 4);
            MinimumSize = new Size(898, 666);
            Name = "Form1";
            StartPosition = FormStartPosition.CenterScreen;
            Text = "FTP Updater";
            FormClosing += Form1_FormClosing;
            Load += Form1_Load;
            menuMain.ResumeLayout(false);
            menuMain.PerformLayout();
            toolMain.ResumeLayout(false);
            toolMain.PerformLayout();
            splitMain.Panel1.ResumeLayout(false);
            splitMain.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitMain).EndInit();
            splitMain.ResumeLayout(false);
            splitPanes.Panel1.ResumeLayout(false);
            splitPanes.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitPanes).EndInit();
            splitPanes.ResumeLayout(false);
            splitLocal.Panel1.ResumeLayout(false);
            splitLocal.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitLocal).EndInit();
            splitLocal.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)gridLocal).EndInit();
            localMenu.ResumeLayout(false);
            pnlLocalAddress.ResumeLayout(false);
            pnlLocalPathBox.ResumeLayout(false);
            pnlLocalPathBox.PerformLayout();
            splitRemote.Panel1.ResumeLayout(false);
            splitRemote.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitRemote).EndInit();
            splitRemote.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)gridRemote).EndInit();
            remoteMenu.ResumeLayout(false);
            pnlRemoteAddress.ResumeLayout(false);
            pnlRemotePathBox.ResumeLayout(false);
            pnlRemotePathBox.PerformLayout();
            tabTransfer.ResumeLayout(false);
            tabQueue.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)gridQueue).EndInit();
            queueMenu.ResumeLayout(false);
            tabDone.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)gridDone).EndInit();
            doneMenu.ResumeLayout(false);
            tabLog.ResumeLayout(false);
            statusStrip.ResumeLayout(false);
            statusStrip.PerformLayout();
            ResumeLayout(false);
            PerformLayout();
        }

        #endregion

        // 맨 위 메뉴
        private ImageList fileIcons;
        private MenuStrip menuMain;
        private ToolStripMenuItem menuFile;
        private ToolStripMenuItem menuFileUploadFiles;
        private ToolStripMenuItem menuFileUploadFolder;
        private ToolStripSeparator menuFileSeparator1;
        private ToolStripMenuItem menuFileLogout;
        private ToolStripMenuItem menuFileExit;
        private ToolStripMenuItem menuServer;
        private ToolStripMenuItem menuServerRefresh;
        private ToolStripSeparator menuServerSeparator1;
        private ToolStripMenuItem menuServerDownload;
        private ToolStripSeparator menuServerSeparator2;
        private ToolStripMenuItem menuServerSync;
        private ToolStripMenuItem menuServerHistory;
        private ToolStripMenuItem menuTransfer;
        private ToolStripMenuItem menuTransferStart;
        private ToolStripMenuItem menuTransferStop;
        private ToolStripSeparator menuTransferSeparator1;
        private ToolStripMenuItem menuAutoStart;
        private ToolStripSeparator menuTransferSeparator2;
        private ToolStripMenuItem menuTransferRetry;
        private ToolStripMenuItem menuTransferClearDone;
        private ToolStripMenuItem menuView;
        private ToolStripMenuItem menuViewLocal;
        private ToolStripMenuItem menuViewTransfers;
        private ToolStripMenuItem menuHelp;
        private ToolStripMenuItem menuHelpUsage;
        private ToolStripMenuItem menuHelpAbout;

        // 툴바
        private ToolStrip toolMain;
        private ToolStripButton tbUploadFiles;
        private ToolStripButton tbUploadFolder;
        private ToolStripButton tbDownload;
        private ToolStripSeparator tbSeparator1;
        private ToolStripButton tbStartTransfer;
        private ToolStripButton tbStopTransfer;
        private ToolStripSeparator tbSeparator2;
        private ToolStripButton tbRefresh;
        private ToolStripButton tbSync;
        private ToolStripButton tbHistory;
        private ToolStripDropDownButton tbAccount;
        private ToolStripComboBox tbUploadMode;
        private ToolStripLabel tbUploadModeLabel;
        private ToolStripMenuItem menuUserName;
        private ToolStripSeparator menuAccountSeparator;
        private ToolStripMenuItem menuLogout;

        // 가운데: 내 PC / 서버
        private SplitContainer splitMain;
        private SplitContainer splitPanes;
        private SplitContainer splitLocal;
        private TreeView treeLocal;
        private DataGridView gridLocal;
        private DataGridViewImageColumn colLocalIcon;
        private DataGridViewTextBoxColumn colLocalName;
        private DataGridViewTextBoxColumn colLocalSize;
        private DataGridViewTextBoxColumn colLocalType;
        private DataGridViewTextBoxColumn colLocalModified;
        private ContextMenuStrip localMenu;
        private ToolStripMenuItem menuLocalUpload;
        private ToolStripSeparator menuLocalSeparator1;
        private ToolStripMenuItem menuLocalOpen;
        private ToolStripMenuItem menuLocalShowInExplorer;
        private ToolStripSeparator menuLocalSeparator2;
        private ToolStripMenuItem menuLocalRefresh;
        private Panel pnlLocalAddress;
        private Panel pnlLocalPathBox;
        private Panel pnlLocalPathGap;
        private TextBox txtLocalPath;
        private Button btnLocalUp;
        private Label lblLocalTitle;
        private SplitContainer splitRemote;
        private TreeView treeRemote;
        private DataGridView gridRemote;
        private DataGridViewImageColumn colRemoteIcon;
        private DataGridViewTextBoxColumn colRemoteName;
        private DataGridViewTextBoxColumn colRemoteSize;
        private DataGridViewTextBoxColumn colRemoteType;
        private DataGridViewTextBoxColumn colRemoteModified;
        private DataGridViewTextBoxColumn colRemoteUploadedBy;
        private ContextMenuStrip remoteMenu;
        private ToolStripMenuItem menuRemoteDownload;
        private ToolStripSeparator menuRemoteSeparator1;
        private ToolStripMenuItem menuRemoteHistory;
        private ToolStripSeparator menuRemoteSeparator3;
        private ToolStripMenuItem menuRemoteRefresh;
        private ToolStripSeparator menuRemoteSeparator4;
        private ToolStripMenuItem menuRemoteDelete;
        private Panel pnlRemoteAddress;
        private Panel pnlRemotePathBox;
        private Panel pnlRemotePathGap;
        private TextBox txtRemotePath;
        private Button btnRemoteUp;
        private Label lblRemoteTitle;

        // 아래: 전송 창
        private TabControl tabTransfer;
        private TabPage tabQueue;
        private DataGridView gridQueue;
        private DataGridViewTextBoxColumn colQueueDirection;
        private DataGridViewTextBoxColumn colQueueMode;
        private DataGridViewTextBoxColumn colQueueLocal;
        private DataGridViewTextBoxColumn colQueueRemote;
        private DataGridViewTextBoxColumn colQueueSize;
        private DataGridViewTextBoxColumn colQueueStatus;
        private ContextMenuStrip queueMenu;
        private ToolStripMenuItem menuQueueRemove;
        private ToolStripMenuItem menuQueueClear;
        private TabPage tabDone;
        private DataGridView gridDone;
        private DataGridViewTextBoxColumn colDoneTime;
        private DataGridViewTextBoxColumn colDoneDirection;
        private DataGridViewTextBoxColumn colDoneMode;
        private DataGridViewTextBoxColumn colDoneLocal;
        private DataGridViewTextBoxColumn colDoneRemote;
        private DataGridViewTextBoxColumn colDoneSize;
        private DataGridViewTextBoxColumn colDoneResult;
        private DataGridViewTextBoxColumn colDoneReason;
        private ContextMenuStrip doneMenu;
        private ToolStripMenuItem menuDoneRetry;
        private ToolStripMenuItem menuDoneClear;
        private TabPage tabLog;
        private ListBox listLog;

        // 맨 아래 상태 표시줄
        private StatusStrip statusStrip;
        private ToolStripStatusLabel lblStatusUser;
        private ToolStripStatusLabel lblStatusServer;
        private ToolStripStatusLabel lblStatus;
        private ToolStripProgressBar progressTransfer;
        private ToolTip toolTip;
    }
}
