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
            DataGridViewCellStyle dataGridViewCellStyle1 = new DataGridViewCellStyle();
            activityBar = new ToolStrip();
            btnActivityExplorer = new ToolStripButton();
            btnActivityQueue = new ToolStripButton();
            btnActivityAccount = new ToolStripButton();
            splitMain = new SplitContainer();
            treeFolders = new TreeView();
            sidebarBar = new ToolStrip();
            lblExplorerTitle = new ToolStripLabel();
            btnRefresh = new ToolStripButton();
            btnNewFolder = new ToolStripButton();
            splitRight = new SplitContainer();
            gridFiles = new DataGridView();
            colFileName = new DataGridViewTextBoxColumn();
            colFileSize = new DataGridViewTextBoxColumn();
            colFileType = new DataGridViewTextBoxColumn();
            colUpdatedAt = new DataGridViewTextBoxColumn();
            lblCurrentFolder = new Label();
            tabBar = new ToolStrip();
            tabCurrentFolder = new ToolStripLabel();
            btnUpload = new ToolStripButton();
            gridQueue = new DataGridView();
            colQueueFile = new DataGridViewTextBoxColumn();
            colQueueTarget = new DataGridViewTextBoxColumn();
            colQueueProgress = new DataGridViewTextBoxColumn();
            colQueueStatus = new DataGridViewTextBoxColumn();
            panelBar = new ToolStrip();
            lblQueueTab = new ToolStripLabel();
            btnClosePanel = new ToolStripButton();
            statusStrip = new StatusStrip();
            lblStatusUser = new ToolStripStatusLabel();
            lblStatusServer = new ToolStripStatusLabel();
            lblStatus = new ToolStripStatusLabel();
            activityBar.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitMain).BeginInit();
            splitMain.Panel1.SuspendLayout();
            splitMain.Panel2.SuspendLayout();
            splitMain.SuspendLayout();
            sidebarBar.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitRight).BeginInit();
            splitRight.Panel1.SuspendLayout();
            splitRight.Panel2.SuspendLayout();
            splitRight.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridFiles).BeginInit();
            tabBar.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridQueue).BeginInit();
            panelBar.SuspendLayout();
            statusStrip.SuspendLayout();
            SuspendLayout();
            //
            // activityBar
            //
            activityBar.AutoSize = false;
            activityBar.CanOverflow = false;
            activityBar.Dock = DockStyle.Left;
            activityBar.GripStyle = ToolStripGripStyle.Hidden;
            activityBar.Items.AddRange(new ToolStripItem[] { btnActivityExplorer, btnActivityQueue, btnActivityAccount });
            activityBar.LayoutStyle = ToolStripLayoutStyle.VerticalStackWithOverflow;
            activityBar.Location = new Point(0, 0);
            activityBar.Name = "activityBar";
            activityBar.Padding = new Padding(0);
            activityBar.Size = new Size(48, 698);
            activityBar.TabIndex = 0;
            //
            // btnActivityExplorer
            //
            btnActivityExplorer.AutoSize = false;
            btnActivityExplorer.DisplayStyle = ToolStripItemDisplayStyle.Image;
            btnActivityExplorer.ImageScaling = ToolStripItemImageScaling.None;
            btnActivityExplorer.Margin = new Padding(0);
            btnActivityExplorer.Name = "btnActivityExplorer";
            btnActivityExplorer.Size = new Size(48, 48);
            btnActivityExplorer.ToolTipText = "탐색기 열기/닫기";
            btnActivityExplorer.Click += btnActivityExplorer_Click;
            //
            // btnActivityQueue
            //
            btnActivityQueue.AutoSize = false;
            btnActivityQueue.DisplayStyle = ToolStripItemDisplayStyle.Image;
            btnActivityQueue.ImageScaling = ToolStripItemImageScaling.None;
            btnActivityQueue.Margin = new Padding(0);
            btnActivityQueue.Name = "btnActivityQueue";
            btnActivityQueue.Size = new Size(48, 48);
            btnActivityQueue.ToolTipText = "업로드 대기열 열기/닫기";
            btnActivityQueue.Click += btnActivityQueue_Click;
            //
            // btnActivityAccount
            //
            btnActivityAccount.Alignment = ToolStripItemAlignment.Right;
            btnActivityAccount.AutoSize = false;
            btnActivityAccount.DisplayStyle = ToolStripItemDisplayStyle.Image;
            btnActivityAccount.ImageScaling = ToolStripItemImageScaling.None;
            btnActivityAccount.Margin = new Padding(0);
            btnActivityAccount.Name = "btnActivityAccount";
            btnActivityAccount.Size = new Size(48, 48);
            btnActivityAccount.ToolTipText = "계정";
            btnActivityAccount.Click += btnActivityAccount_Click;
            //
            // splitMain
            //
            splitMain.Dock = DockStyle.Fill;
            splitMain.Location = new Point(48, 0);
            splitMain.Name = "splitMain";
            //
            // splitMain.Panel1
            //
            splitMain.Panel1.Controls.Add(treeFolders);
            splitMain.Panel1.Controls.Add(sidebarBar);
            //
            // splitMain.Panel2
            //
            splitMain.Panel2.Controls.Add(splitRight);
            splitMain.Size = new Size(1152, 698);
            splitMain.SplitterDistance = 260;
            splitMain.SplitterWidth = 3;
            splitMain.TabIndex = 1;
            splitMain.TabStop = false;
            //
            // treeFolders
            //
            treeFolders.Dock = DockStyle.Fill;
            treeFolders.HideSelection = false;
            treeFolders.Location = new Point(0, 35);
            treeFolders.Name = "treeFolders";
            treeFolders.Size = new Size(260, 663);
            treeFolders.TabIndex = 1;
            treeFolders.BeforeExpand += treeFolders_BeforeExpand;
            treeFolders.AfterSelect += treeFolders_AfterSelect;
            //
            // sidebarBar
            //
            sidebarBar.CanOverflow = false;
            sidebarBar.GripStyle = ToolStripGripStyle.Hidden;
            sidebarBar.Items.AddRange(new ToolStripItem[] { lblExplorerTitle, btnRefresh, btnNewFolder });
            sidebarBar.Location = new Point(0, 0);
            sidebarBar.Name = "sidebarBar";
            sidebarBar.Padding = new Padding(12, 6, 8, 6);
            sidebarBar.Size = new Size(260, 35);
            sidebarBar.TabIndex = 0;
            //
            // lblExplorerTitle
            //
            lblExplorerTitle.Name = "lblExplorerTitle";
            lblExplorerTitle.Size = new Size(43, 20);
            lblExplorerTitle.Text = "탐색기";
            //
            // btnRefresh
            //
            btnRefresh.Alignment = ToolStripItemAlignment.Right;
            btnRefresh.DisplayStyle = ToolStripItemDisplayStyle.Image;
            btnRefresh.Name = "btnRefresh";
            btnRefresh.Size = new Size(23, 20);
            btnRefresh.ToolTipText = "새로고침";
            btnRefresh.Click += btnRefresh_Click;
            //
            // btnNewFolder
            //
            btnNewFolder.Alignment = ToolStripItemAlignment.Right;
            btnNewFolder.DisplayStyle = ToolStripItemDisplayStyle.Image;
            btnNewFolder.Name = "btnNewFolder";
            btnNewFolder.Size = new Size(23, 20);
            btnNewFolder.ToolTipText = "새 폴더";
            btnNewFolder.Click += btnNewFolder_Click;
            //
            // splitRight
            //
            splitRight.Dock = DockStyle.Fill;
            splitRight.Location = new Point(0, 0);
            splitRight.Name = "splitRight";
            splitRight.Orientation = Orientation.Horizontal;
            //
            // splitRight.Panel1
            //
            splitRight.Panel1.Controls.Add(gridFiles);
            splitRight.Panel1.Controls.Add(lblCurrentFolder);
            splitRight.Panel1.Controls.Add(tabBar);
            //
            // splitRight.Panel2
            //
            splitRight.Panel2.Controls.Add(gridQueue);
            splitRight.Panel2.Controls.Add(panelBar);
            splitRight.Size = new Size(889, 698);
            splitRight.SplitterDistance = 470;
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
            gridFiles.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.AutoSize;
            gridFiles.Columns.AddRange(new DataGridViewColumn[] { colFileName, colFileSize, colFileType, colUpdatedAt });
            gridFiles.Dock = DockStyle.Fill;
            gridFiles.Location = new Point(0, 61);
            gridFiles.Name = "gridFiles";
            gridFiles.ReadOnly = true;
            gridFiles.RowHeadersVisible = false;
            gridFiles.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridFiles.Size = new Size(889, 409);
            gridFiles.TabIndex = 2;
            gridFiles.Scroll += gridFiles_Scroll;
            gridFiles.DragDrop += gridFiles_DragDrop;
            gridFiles.DragEnter += gridFiles_DragEnter;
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
            dataGridViewCellStyle1.Alignment = DataGridViewContentAlignment.MiddleRight;
            colFileSize.DefaultCellStyle = dataGridViewCellStyle1;
            colFileSize.HeaderText = "크기";
            colFileSize.Name = "colFileSize";
            colFileSize.ReadOnly = true;
            //
            // colFileType
            //
            colFileType.HeaderText = "형식";
            colFileType.Name = "colFileType";
            colFileType.ReadOnly = true;
            colFileType.Width = 90;
            //
            // colUpdatedAt
            //
            colUpdatedAt.HeaderText = "수정일";
            colUpdatedAt.Name = "colUpdatedAt";
            colUpdatedAt.ReadOnly = true;
            colUpdatedAt.Width = 150;
            //
            // lblCurrentFolder
            //
            lblCurrentFolder.Dock = DockStyle.Top;
            lblCurrentFolder.Location = new Point(0, 35);
            lblCurrentFolder.Name = "lblCurrentFolder";
            lblCurrentFolder.Padding = new Padding(14, 0, 0, 0);
            lblCurrentFolder.Size = new Size(889, 26);
            lblCurrentFolder.TabIndex = 1;
            lblCurrentFolder.TextAlign = ContentAlignment.MiddleLeft;
            //
            // tabBar
            //
            tabBar.CanOverflow = false;
            tabBar.GripStyle = ToolStripGripStyle.Hidden;
            tabBar.Items.AddRange(new ToolStripItem[] { tabCurrentFolder, btnUpload });
            tabBar.Location = new Point(0, 0);
            tabBar.Name = "tabBar";
            tabBar.Padding = new Padding(0);
            tabBar.Size = new Size(889, 35);
            tabBar.TabIndex = 0;
            //
            // tabCurrentFolder
            //
            tabCurrentFolder.Margin = new Padding(0);
            tabCurrentFolder.Name = "tabCurrentFolder";
            tabCurrentFolder.Padding = new Padding(14, 8, 18, 8);
            tabCurrentFolder.Size = new Size(100, 35);
            tabCurrentFolder.Tag = "tab";
            tabCurrentFolder.Text = "파일 목록";
            //
            // btnUpload
            //
            btnUpload.Alignment = ToolStripItemAlignment.Right;
            btnUpload.Margin = new Padding(0, 5, 10, 5);
            btnUpload.Name = "btnUpload";
            btnUpload.Padding = new Padding(8, 2, 8, 2);
            btnUpload.Size = new Size(95, 26);
            btnUpload.Tag = "primary";
            btnUpload.Text = "파일 업로드";
            btnUpload.Click += btnUpload_Click;
            //
            // gridQueue
            //
            gridQueue.AllowUserToAddRows = false;
            gridQueue.AllowUserToDeleteRows = false;
            gridQueue.AllowUserToResizeRows = false;
            gridQueue.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.AutoSize;
            gridQueue.Columns.AddRange(new DataGridViewColumn[] { colQueueFile, colQueueTarget, colQueueProgress, colQueueStatus });
            gridQueue.Dock = DockStyle.Fill;
            gridQueue.Location = new Point(0, 35);
            gridQueue.Name = "gridQueue";
            gridQueue.ReadOnly = true;
            gridQueue.RowHeadersVisible = false;
            gridQueue.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridQueue.Size = new Size(889, 190);
            gridQueue.TabIndex = 1;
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
            colQueueProgress.HeaderText = "진행률";
            colQueueProgress.Name = "colQueueProgress";
            colQueueProgress.ReadOnly = true;
            colQueueProgress.Width = 170;
            //
            // colQueueStatus
            //
            colQueueStatus.HeaderText = "상태";
            colQueueStatus.Name = "colQueueStatus";
            colQueueStatus.ReadOnly = true;
            colQueueStatus.Width = 90;
            //
            // panelBar
            //
            panelBar.CanOverflow = false;
            panelBar.GripStyle = ToolStripGripStyle.Hidden;
            panelBar.Items.AddRange(new ToolStripItem[] { lblQueueTab, btnClosePanel });
            panelBar.Location = new Point(0, 0);
            panelBar.Name = "panelBar";
            panelBar.Padding = new Padding(8, 0, 8, 0);
            panelBar.Size = new Size(889, 35);
            panelBar.TabIndex = 0;
            //
            // lblQueueTab
            //
            lblQueueTab.Name = "lblQueueTab";
            lblQueueTab.Padding = new Padding(6, 8, 6, 8);
            lblQueueTab.Size = new Size(95, 35);
            lblQueueTab.Tag = "paneltab";
            lblQueueTab.Text = "업로드 대기열";
            //
            // btnClosePanel
            //
            btnClosePanel.Alignment = ToolStripItemAlignment.Right;
            btnClosePanel.DisplayStyle = ToolStripItemDisplayStyle.Image;
            btnClosePanel.Name = "btnClosePanel";
            btnClosePanel.Size = new Size(23, 32);
            btnClosePanel.ToolTipText = "패널 닫기";
            btnClosePanel.Click += btnActivityQueue_Click;
            //
            // statusStrip
            //
            statusStrip.Items.AddRange(new ToolStripItem[] { lblStatusUser, lblStatusServer, lblStatus });
            statusStrip.Location = new Point(0, 698);
            statusStrip.Name = "statusStrip";
            statusStrip.Size = new Size(1200, 22);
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
            lblStatus.Size = new Size(1145, 17);
            lblStatus.Spring = true;
            lblStatus.Text = "준비";
            lblStatus.TextAlign = ContentAlignment.MiddleRight;
            //
            // Form1
            //
            AutoScaleDimensions = new SizeF(7F, 17F);
            AutoScaleMode = AutoScaleMode.Font;
            ClientSize = new Size(1200, 720);
            Controls.Add(splitMain);
            Controls.Add(activityBar);
            Controls.Add(statusStrip);
            MinimumSize = new Size(800, 500);
            Name = "Form1";
            StartPosition = FormStartPosition.CenterScreen;
            Text = "FTP Updater";
            Load += Form1_Load;
            activityBar.ResumeLayout(false);
            activityBar.PerformLayout();
            splitMain.Panel1.ResumeLayout(false);
            splitMain.Panel1.PerformLayout();
            splitMain.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitMain).EndInit();
            splitMain.ResumeLayout(false);
            sidebarBar.ResumeLayout(false);
            sidebarBar.PerformLayout();
            splitRight.Panel1.ResumeLayout(false);
            splitRight.Panel1.PerformLayout();
            splitRight.Panel2.ResumeLayout(false);
            splitRight.Panel2.PerformLayout();
            ((System.ComponentModel.ISupportInitialize)splitRight).EndInit();
            splitRight.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)gridFiles).EndInit();
            tabBar.ResumeLayout(false);
            tabBar.PerformLayout();
            ((System.ComponentModel.ISupportInitialize)gridQueue).EndInit();
            panelBar.ResumeLayout(false);
            panelBar.PerformLayout();
            statusStrip.ResumeLayout(false);
            statusStrip.PerformLayout();
            ResumeLayout(false);
            PerformLayout();
        }

        #endregion

        private ToolStrip activityBar;
        private ToolStripButton btnActivityExplorer;
        private ToolStripButton btnActivityQueue;
        private ToolStripButton btnActivityAccount;
        private SplitContainer splitMain;
        private TreeView treeFolders;
        private ToolStrip sidebarBar;
        private ToolStripLabel lblExplorerTitle;
        private ToolStripButton btnRefresh;
        private ToolStripButton btnNewFolder;
        private SplitContainer splitRight;
        private DataGridView gridFiles;
        private DataGridViewTextBoxColumn colFileName;
        private DataGridViewTextBoxColumn colFileSize;
        private DataGridViewTextBoxColumn colFileType;
        private DataGridViewTextBoxColumn colUpdatedAt;
        private Label lblCurrentFolder;
        private ToolStrip tabBar;
        private ToolStripLabel tabCurrentFolder;
        private ToolStripButton btnUpload;
        private DataGridView gridQueue;
        private DataGridViewTextBoxColumn colQueueFile;
        private DataGridViewTextBoxColumn colQueueTarget;
        private DataGridViewTextBoxColumn colQueueProgress;
        private DataGridViewTextBoxColumn colQueueStatus;
        private ToolStrip panelBar;
        private ToolStripLabel lblQueueTab;
        private ToolStripButton btnClosePanel;
        private StatusStrip statusStrip;
        private ToolStripStatusLabel lblStatusUser;
        private ToolStripStatusLabel lblStatusServer;
        private ToolStripStatusLabel lblStatus;
    }
}
