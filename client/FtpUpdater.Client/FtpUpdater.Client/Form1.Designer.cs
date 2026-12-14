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
            DataGridViewCellStyle dataGridViewCellStyle2 = new DataGridViewCellStyle();
            toolStrip = new ToolStrip();
            btnUpload = new ToolStripButton();
            btnNewFolder = new ToolStripButton();
            toolStripSeparator1 = new ToolStripSeparator();
            btnRefresh = new ToolStripButton();
            splitMain = new SplitContainer();
            treeFolders = new TreeView();
            splitRight = new SplitContainer();
            gridFiles = new DataGridView();
            colFileName = new DataGridViewTextBoxColumn();
            colFileSize = new DataGridViewTextBoxColumn();
            colFileType = new DataGridViewTextBoxColumn();
            colUpdatedAt = new DataGridViewTextBoxColumn();
            lblCurrentFolder = new Label();
            gridQueue = new DataGridView();
            colQueueFile = new DataGridViewTextBoxColumn();
            colQueueTarget = new DataGridViewTextBoxColumn();
            colQueueProgress = new DataGridViewTextBoxColumn();
            colQueueStatus = new DataGridViewTextBoxColumn();
            lblQueue = new Label();
            statusStrip = new StatusStrip();
            lblStatus = new ToolStripStatusLabel();
            toolStrip.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitMain).BeginInit();
            splitMain.Panel1.SuspendLayout();
            splitMain.Panel2.SuspendLayout();
            splitMain.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)splitRight).BeginInit();
            splitRight.Panel1.SuspendLayout();
            splitRight.Panel2.SuspendLayout();
            splitRight.SuspendLayout();
            ((System.ComponentModel.ISupportInitialize)gridFiles).BeginInit();
            ((System.ComponentModel.ISupportInitialize)gridQueue).BeginInit();
            statusStrip.SuspendLayout();
            SuspendLayout();
            //
            // toolStrip
            //
            toolStrip.GripStyle = ToolStripGripStyle.Hidden;
            toolStrip.Items.AddRange(new ToolStripItem[] { btnUpload, btnNewFolder, toolStripSeparator1, btnRefresh });
            toolStrip.Location = new Point(0, 0);
            toolStrip.Name = "toolStrip";
            toolStrip.Padding = new Padding(6, 3, 6, 3);
            toolStrip.Size = new Size(1100, 31);
            toolStrip.TabIndex = 0;
            //
            // btnUpload
            //
            btnUpload.DisplayStyle = ToolStripItemDisplayStyle.Text;
            btnUpload.Name = "btnUpload";
            btnUpload.Size = new Size(71, 22);
            btnUpload.Text = "파일 업로드";
            btnUpload.Click += btnUpload_Click;
            //
            // btnNewFolder
            //
            btnNewFolder.DisplayStyle = ToolStripItemDisplayStyle.Text;
            btnNewFolder.Name = "btnNewFolder";
            btnNewFolder.Size = new Size(47, 22);
            btnNewFolder.Text = "새 폴더";
            btnNewFolder.Click += btnNewFolder_Click;
            //
            // toolStripSeparator1
            //
            toolStripSeparator1.Name = "toolStripSeparator1";
            toolStripSeparator1.Size = new Size(6, 25);
            //
            // btnRefresh
            //
            btnRefresh.DisplayStyle = ToolStripItemDisplayStyle.Text;
            btnRefresh.Name = "btnRefresh";
            btnRefresh.Size = new Size(59, 22);
            btnRefresh.Text = "새로고침";
            btnRefresh.Click += btnRefresh_Click;
            //
            // splitMain
            //
            splitMain.Dock = DockStyle.Fill;
            splitMain.Location = new Point(0, 31);
            splitMain.Name = "splitMain";
            //
            // splitMain.Panel1
            //
            splitMain.Panel1.Controls.Add(treeFolders);
            //
            // splitMain.Panel2
            //
            splitMain.Panel2.Controls.Add(splitRight);
            splitMain.Size = new Size(1100, 597);
            splitMain.SplitterDistance = 260;
            splitMain.TabIndex = 1;
            //
            // treeFolders
            //
            treeFolders.Dock = DockStyle.Fill;
            treeFolders.HideSelection = false;
            treeFolders.Location = new Point(0, 0);
            treeFolders.Name = "treeFolders";
            treeFolders.Size = new Size(260, 597);
            treeFolders.TabIndex = 0;
            treeFolders.BeforeExpand += treeFolders_BeforeExpand;
            treeFolders.AfterSelect += treeFolders_AfterSelect;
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
            //
            // splitRight.Panel2
            //
            splitRight.Panel2.Controls.Add(gridQueue);
            splitRight.Panel2.Controls.Add(lblQueue);
            splitRight.Size = new Size(836, 597);
            splitRight.SplitterDistance = 400;
            splitRight.TabIndex = 0;
            //
            // gridFiles
            //
            gridFiles.AllowDrop = true;
            gridFiles.AllowUserToAddRows = false;
            gridFiles.AllowUserToDeleteRows = false;
            gridFiles.AllowUserToResizeRows = false;
            gridFiles.BackgroundColor = SystemColors.Window;
            gridFiles.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.AutoSize;
            gridFiles.Columns.AddRange(new DataGridViewColumn[] { colFileName, colFileSize, colFileType, colUpdatedAt });
            gridFiles.Dock = DockStyle.Fill;
            gridFiles.Location = new Point(0, 28);
            gridFiles.Name = "gridFiles";
            gridFiles.ReadOnly = true;
            gridFiles.RowHeadersVisible = false;
            gridFiles.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridFiles.Size = new Size(836, 372);
            gridFiles.TabIndex = 1;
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
            colUpdatedAt.Width = 140;
            //
            // lblCurrentFolder
            //
            lblCurrentFolder.Dock = DockStyle.Top;
            lblCurrentFolder.Location = new Point(0, 0);
            lblCurrentFolder.Name = "lblCurrentFolder";
            lblCurrentFolder.Padding = new Padding(6, 0, 0, 0);
            lblCurrentFolder.Size = new Size(836, 28);
            lblCurrentFolder.TabIndex = 0;
            lblCurrentFolder.Text = "파일 목록";
            lblCurrentFolder.TextAlign = ContentAlignment.MiddleLeft;
            //
            // gridQueue
            //
            gridQueue.AllowUserToAddRows = false;
            gridQueue.AllowUserToDeleteRows = false;
            gridQueue.AllowUserToResizeRows = false;
            gridQueue.BackgroundColor = SystemColors.Window;
            gridQueue.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.AutoSize;
            gridQueue.Columns.AddRange(new DataGridViewColumn[] { colQueueFile, colQueueTarget, colQueueProgress, colQueueStatus });
            gridQueue.Dock = DockStyle.Fill;
            gridQueue.Location = new Point(0, 28);
            gridQueue.Name = "gridQueue";
            gridQueue.ReadOnly = true;
            gridQueue.RowHeadersVisible = false;
            gridQueue.SelectionMode = DataGridViewSelectionMode.FullRowSelect;
            gridQueue.Size = new Size(836, 165);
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
            colQueueTarget.Width = 160;
            //
            // colQueueProgress
            //
            dataGridViewCellStyle2.Alignment = DataGridViewContentAlignment.MiddleRight;
            colQueueProgress.DefaultCellStyle = dataGridViewCellStyle2;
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
            // lblQueue
            //
            lblQueue.Dock = DockStyle.Top;
            lblQueue.Location = new Point(0, 0);
            lblQueue.Name = "lblQueue";
            lblQueue.Padding = new Padding(6, 0, 0, 0);
            lblQueue.Size = new Size(836, 28);
            lblQueue.TabIndex = 0;
            lblQueue.Text = "업로드 대기열";
            lblQueue.TextAlign = ContentAlignment.MiddleLeft;
            //
            // statusStrip
            //
            statusStrip.Items.AddRange(new ToolStripItem[] { lblStatus });
            statusStrip.Location = new Point(0, 628);
            statusStrip.Name = "statusStrip";
            statusStrip.Size = new Size(1100, 22);
            statusStrip.TabIndex = 2;
            //
            // lblStatus
            //
            lblStatus.Name = "lblStatus";
            lblStatus.Size = new Size(31, 17);
            lblStatus.Text = "준비";
            //
            // Form1
            //
            AutoScaleDimensions = new SizeF(7F, 15F);
            AutoScaleMode = AutoScaleMode.Font;
            ClientSize = new Size(1100, 650);
            Controls.Add(splitMain);
            Controls.Add(statusStrip);
            Controls.Add(toolStrip);
            MinimumSize = new Size(800, 500);
            Name = "Form1";
            StartPosition = FormStartPosition.CenterScreen;
            Text = "FTP Updater";
            Load += Form1_Load;
            toolStrip.ResumeLayout(false);
            toolStrip.PerformLayout();
            splitMain.Panel1.ResumeLayout(false);
            splitMain.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitMain).EndInit();
            splitMain.ResumeLayout(false);
            splitRight.Panel1.ResumeLayout(false);
            splitRight.Panel2.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)splitRight).EndInit();
            splitRight.ResumeLayout(false);
            ((System.ComponentModel.ISupportInitialize)gridFiles).EndInit();
            ((System.ComponentModel.ISupportInitialize)gridQueue).EndInit();
            statusStrip.ResumeLayout(false);
            statusStrip.PerformLayout();
            ResumeLayout(false);
            PerformLayout();
        }

        #endregion

        private ToolStrip toolStrip;
        private ToolStripButton btnUpload;
        private ToolStripButton btnNewFolder;
        private ToolStripSeparator toolStripSeparator1;
        private ToolStripButton btnRefresh;
        private SplitContainer splitMain;
        private TreeView treeFolders;
        private SplitContainer splitRight;
        private DataGridView gridFiles;
        private DataGridViewTextBoxColumn colFileName;
        private DataGridViewTextBoxColumn colFileSize;
        private DataGridViewTextBoxColumn colFileType;
        private DataGridViewTextBoxColumn colUpdatedAt;
        private Label lblCurrentFolder;
        private DataGridView gridQueue;
        private DataGridViewTextBoxColumn colQueueFile;
        private DataGridViewTextBoxColumn colQueueTarget;
        private DataGridViewTextBoxColumn colQueueProgress;
        private DataGridViewTextBoxColumn colQueueStatus;
        private Label lblQueue;
        private StatusStrip statusStrip;
        private ToolStripStatusLabel lblStatus;
    }
}
