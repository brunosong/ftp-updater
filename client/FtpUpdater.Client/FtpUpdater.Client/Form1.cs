using System.Drawing.Drawing2D;
using FtpUpdater.Client.Models;
using FtpUpdater.Client.Services;
using FtpUpdater.Client.UI;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 메인 화면.
    /// 왼쪽: 폴더 트리 / 오른쪽 위: 선택한 폴더의 파일 목록 / 오른쪽 아래: 업로드 대기열
    /// </summary>
    public partial class Form1 : Form
    {
        // 한 번에 불러올 파일 개수 (페이징 단위)
        private const int PageSize = 200;

        // 트리에서 아직 펼쳐보지 않은 폴더 밑에 넣어두는 "자리표시" 노드의 글자
        private const string LoadingText = "불러오는 중...";

        // 지금은 가짜 데이터. Java API가 생기면 이 한 줄만 바꾸면 됩니다.
        private readonly IFileListService _service = new MockFileListService();

        private readonly ApiClient _api;

        /// <summary>로그아웃 버튼으로 닫았는지 (Program.cs가 보고 로그인 창을 다시 띄웁니다)</summary>
        public bool LogoutRequested { get; private set; }

        private FolderItem? _currentFolder;      // 지금 보고 있는 폴더
        private string _currentFolderPath = "";  // 지금 보고 있는 폴더 경로 (예: /images/product)
        private long? _lastFileId;               // 마지막으로 불러온 파일 번호 (다음 페이지 기준)
        private bool _hasMore;                   // 더 불러올 파일이 남았는지
        private bool _isLoading;                 // 지금 불러오는 중인지 (중복 요청 방지)

        public Form1(ApiClient api)
        {
            _api = api;
            InitializeComponent();
            AddUserInfoToToolbar();
            ApplyTheme();
        }

        // 툴바 오른쪽에 "홍길동 님  [로그아웃]" 표시
        private void AddUserInfoToToolbar()
        {
            var btnLogout = new ToolStripButton("로그아웃") { Alignment = ToolStripItemAlignment.Right };
            btnLogout.Click += (_, _) =>
            {
                LogoutRequested = true;
                Close();
            };

            var lblUser = new ToolStripLabel($"{_api.CurrentUser?.DisplayName} 님")
            {
                Alignment = ToolStripItemAlignment.Right,
                ForeColor = Theme.TextSecondary,
            };

            // 오른쪽 정렬은 먼저 넣은 것이 가장 오른쪽에 옵니다.
            toolStrip.Items.Add(btnLogout);
            toolStrip.Items.Add(lblUser);
        }

        // ───────────────────────── 디자인 적용 ─────────────────────────

        private void ApplyTheme()
        {
            BackColor = Theme.Background;
            int gap = LogicalToDeviceUnits(10);
            int iconSize = LogicalToDeviceUnits(16);

            // 위쪽 툴바: 아이콘 + 글자, "파일 업로드"는 파란색 주요 버튼
            toolStrip.ImageScalingSize = new Size(iconSize, iconSize);
            SetToolButton(btnUpload, Theme.GlyphUpload, primary: true);
            SetToolButton(btnNewFolder, Theme.GlyphNewFolder, primary: false);
            SetToolButton(btnRefresh, Theme.GlyphRefresh, primary: false);
            Theme.StyleToolStrip(toolStrip);
            Theme.StyleStatusStrip(statusStrip);

            // 화면 영역 사이 간격과 흰색 카드 모양
            foreach (var split in new[] { splitMain, splitRight })
            {
                split.BackColor = Theme.Background;
                split.SplitterWidth = gap;
                split.TabStop = false;
            }
            splitMain.Panel1.Padding = new Padding(gap, gap, 1, gap);
            splitMain.Panel2.Padding = new Padding(0, gap, gap, gap);
            splitRight.Panel1.Padding = new Padding(1);
            splitRight.Panel2.Padding = new Padding(1);
            Theme.MakeCard(splitMain.Panel1);
            Theme.MakeCard(splitRight.Panel1);
            Theme.MakeCard(splitRight.Panel2);

            // 폴더 트리 + 제목 줄 + 폴더 아이콘
            var lblFolders = new Label { Text = "폴더", Dock = DockStyle.Top };
            splitMain.Panel1.Controls.Add(lblFolders);
            Theme.StyleHeader(lblFolders);
            Theme.StyleTree(treeFolders);
            var folderIconSize = LogicalToDeviceUnits(18);
            var folderImages = new ImageList
            {
                ColorDepth = ColorDepth.Depth32Bit,
                ImageSize = new Size(folderIconSize, folderIconSize),
            };
            folderImages.Images.Add(Theme.CreateFolderIcon(folderIconSize));
            treeFolders.ImageList = folderImages;

            // 파일 목록과 업로드 대기열
            Theme.StyleHeader(lblCurrentFolder);
            Theme.StyleHeader(lblQueue);
            Theme.StyleGrid(gridFiles);
            Theme.StyleGrid(gridQueue);

            // 비어 있을 때 안내 문구, 진행률 막대, 상태 색깔
            gridFiles.Paint += gridFiles_Paint;
            gridQueue.Paint += gridQueue_Paint;
            gridQueue.CellPainting += gridQueue_CellPainting;
            gridQueue.CellFormatting += gridQueue_CellFormatting;

            // 대기열 쪽에 파일을 끌어다 놓아도 추가되게 합니다.
            gridQueue.AllowDrop = true;
            gridQueue.DragEnter += gridFiles_DragEnter;
            gridQueue.DragDrop += gridFiles_DragDrop;
        }

        private void SetToolButton(ToolStripButton button, string glyph, bool primary)
        {
            int size = LogicalToDeviceUnits(16);
            button.Image = Theme.CreateIcon(glyph, primary ? Color.White : Theme.TextPrimary, size);
            button.DisplayStyle = ToolStripItemDisplayStyle.ImageAndText;
            button.TextImageRelation = TextImageRelation.ImageBeforeText;
            if (primary) button.Tag = "primary";
        }

        // ───────────────────────── 화면이 처음 열릴 때 ─────────────────────────

        private async void Form1_Load(object? sender, EventArgs e)
        {
            await LoadRootFoldersAsync();
        }

        // ───────────────────────── 폴더 트리 ─────────────────────────

        private async Task LoadRootFoldersAsync()
        {
            SetStatus("폴더 목록을 불러오는 중...");
            treeFolders.Nodes.Clear();

            var folders = await _service.GetChildFoldersAsync(null);
            foreach (var folder in folders)
            {
                treeFolders.Nodes.Add(CreateFolderNode(folder));
            }

            SetStatus($"폴더 {folders.Count}개를 불러왔습니다.");
        }

        private static TreeNode CreateFolderNode(FolderItem folder)
        {
            var node = new TreeNode($"{folder.Name}  ({folder.FileCount:N0})") { Tag = folder };

            // 하위 폴더가 있으면 펼침 화살표가 보이도록 자리표시 노드를 하나 넣어둡니다.
            // 실제 하위 폴더는 사용자가 펼칠 때 불러옵니다 (필요한 만큼만 불러오기).
            if (folder.HasChildren)
            {
                node.Nodes.Add(new TreeNode(LoadingText));
            }
            return node;
        }

        // 폴더를 펼치기 직전: 하위 폴더를 아직 안 불러왔으면 불러옵니다.
        private async void treeFolders_BeforeExpand(object? sender, TreeViewCancelEventArgs e)
        {
            var node = e.Node;
            if (node?.Tag is not FolderItem folder) return;

            bool notLoadedYet = node.Nodes.Count == 1 && node.Nodes[0].Tag is null;
            if (!notLoadedYet) return;

            var children = await _service.GetChildFoldersAsync(folder.Id);
            node.Nodes.Clear();
            foreach (var child in children)
            {
                node.Nodes.Add(CreateFolderNode(child));
            }
        }

        // 폴더를 클릭했을 때: 오른쪽에 그 폴더의 파일 목록을 보여줍니다.
        private async void treeFolders_AfterSelect(object? sender, TreeViewEventArgs e)
        {
            if (e.Node?.Tag is not FolderItem folder) return;

            _currentFolder = folder;
            _currentFolderPath = GetFolderPath(e.Node);
            _lastFileId = null;
            _hasMore = true;
            gridFiles.Rows.Clear();
            lblCurrentFolder.Text = _currentFolderPath;

            await LoadNextPageAsync();
        }

        private static string GetFolderPath(TreeNode node)
        {
            var names = new List<string>();
            for (var n = node; n is not null; n = n.Parent)
            {
                if (n.Tag is FolderItem f) names.Insert(0, f.Name);
            }
            return "/" + string.Join("/", names);
        }

        // ───────────────────────── 파일 목록 (페이징) ─────────────────────────

        private async Task LoadNextPageAsync()
        {
            if (_currentFolder is null || _isLoading || !_hasMore) return;

            _isLoading = true;
            gridFiles.Invalidate();
            var folder = _currentFolder;
            try
            {
                SetStatus("파일 목록을 불러오는 중...");
                var files = await _service.GetFilesAsync(folder.Id, _lastFileId, PageSize);

                // 불러오는 사이에 사용자가 다른 폴더를 눌렀으면 이 결과는 버립니다.
                if (_currentFolder != folder) return;

                foreach (var file in files)
                {
                    gridFiles.Rows.Add(
                        file.Name,
                        FormatSize(file.Size),
                        Path.GetExtension(file.Name).TrimStart('.').ToUpperInvariant(),
                        file.UpdatedAt.ToString("yyyy-MM-dd HH:mm"));
                }

                if (files.Count > 0) _lastFileId = files[^1].Id;
                _hasMore = files.Count == PageSize;

                SetStatus($"{gridFiles.RowCount:N0} / {folder.FileCount:N0}건 표시"
                          + (_hasMore ? "  ·  아래로 스크롤하면 더 불러옵니다" : ""));
            }
            finally
            {
                _isLoading = false;
                gridFiles.Invalidate();
            }
        }

        // 스크롤이 바닥 근처에 오면 다음 페이지를 불러옵니다.
        private async void gridFiles_Scroll(object? sender, ScrollEventArgs e)
        {
            if (!_hasMore || _isLoading || gridFiles.RowCount == 0) return;

            int lastVisibleRow = gridFiles.FirstDisplayedScrollingRowIndex + gridFiles.DisplayedRowCount(false);
            if (lastVisibleRow >= gridFiles.RowCount - 20)
            {
                await LoadNextPageAsync();
            }
        }

        // 파일 목록이 비어 있을 때 가운데 안내 문구
        private void gridFiles_Paint(object? sender, PaintEventArgs e)
        {
            if (gridFiles.RowCount > 0) return;

            string message = _currentFolder is null ? "왼쪽에서 폴더를 선택하세요."
                           : _isLoading ? "불러오는 중..."
                           : "이 폴더는 비어 있습니다.";
            Theme.DrawEmptyMessage(e.Graphics, gridFiles, message);
        }

        // ───────────────────────── 업로드 대기열 ─────────────────────────

        private void btnUpload_Click(object? sender, EventArgs e)
        {
            if (!EnsureFolderSelected()) return;

            using var dialog = new OpenFileDialog
            {
                Title = "업로드할 파일 선택",
                Multiselect = true,
            };
            if (dialog.ShowDialog(this) == DialogResult.OK)
            {
                AddToUploadQueue(dialog.FileNames);
            }
        }

        // 탐색기에서 파일을 끌어다 목록 위에 놓으면 대기열에 추가합니다.
        private void gridFiles_DragEnter(object? sender, DragEventArgs e)
        {
            bool isFile = e.Data?.GetDataPresent(DataFormats.FileDrop) == true;
            e.Effect = isFile ? DragDropEffects.Copy : DragDropEffects.None;
        }

        private void gridFiles_DragDrop(object? sender, DragEventArgs e)
        {
            if (!EnsureFolderSelected()) return;

            if (e.Data?.GetData(DataFormats.FileDrop) is string[] paths)
            {
                // 폴더는 빼고 파일만 추가합니다. (폴더 통째 업로드는 나중에)
                AddToUploadQueue(paths.Where(File.Exists));
            }
        }

        private void AddToUploadQueue(IEnumerable<string> localPaths)
        {
            int count = 0;
            foreach (var path in localPaths)
            {
                // 진행률은 숫자(0~100)로 넣고, 그리는 건 gridQueue_CellPainting에서 막대로 그립니다.
                int rowIndex = gridQueue.Rows.Add(Path.GetFileName(path), _currentFolderPath, 0, "대기");
                gridQueue.Rows[rowIndex].Tag = path; // 실제 업로드할 때 쓸 내 PC 경로
                count++;
            }
            lblQueue.Text = $"업로드 대기열  ({gridQueue.RowCount}개)";
            SetStatus($"{count}개 파일을 대기열에 추가했습니다. (실제 업로드는 다음 단계에서 연결합니다)");
        }

        private bool EnsureFolderSelected()
        {
            if (_currentFolder is not null) return true;
            MessageBox.Show(this, "업로드할 폴더를 왼쪽에서 먼저 선택하세요.", "알림",
                MessageBoxButtons.OK, MessageBoxIcon.Information);
            return false;
        }

        // 대기열이 비어 있을 때 가운데 안내 문구
        private void gridQueue_Paint(object? sender, PaintEventArgs e)
        {
            if (gridQueue.RowCount > 0) return;
            Theme.DrawEmptyMessage(e.Graphics, gridQueue,
                "업로드할 파일을 여기로 끌어다 놓거나 [파일 업로드] 버튼을 누르세요.");
        }

        // 진행률 칸을 막대 그래프로 그립니다.
        private void gridQueue_CellPainting(object? sender, DataGridViewCellPaintingEventArgs e)
        {
            if (e.RowIndex < 0 || e.ColumnIndex != colQueueProgress.Index) return;

            e.PaintBackground(e.ClipBounds, true);

            int percent = e.Value is int p ? Math.Clamp(p, 0, 100) : 0;
            var g = e.Graphics!;
            g.SmoothingMode = SmoothingMode.AntiAlias;

            int pad = LogicalToDeviceUnits(10);
            int barHeight = LogicalToDeviceUnits(6);
            int textWidth = LogicalToDeviceUnits(44);
            var cell = e.CellBounds;

            var track = new RectangleF(
                cell.X + pad,
                cell.Y + (cell.Height - barHeight) / 2f,
                Math.Max(0, cell.Width - pad * 2 - textWidth),
                barHeight);

            using (var trackPath = Theme.RoundedRect(track, barHeight / 2f))
            using (var trackBrush = new SolidBrush(Theme.Border))
            {
                g.FillPath(trackBrush, trackPath);
            }

            float fillWidth = track.Width * percent / 100f;
            if (fillWidth >= 1)
            {
                var fill = new RectangleF(track.X, track.Y, fillWidth, track.Height);
                using var fillPath = Theme.RoundedRect(fill, barHeight / 2f);
                using var fillBrush = new SolidBrush(percent == 100 ? Theme.Success : Theme.Accent);
                g.FillPath(fillBrush, fillPath);
            }

            var textArea = new Rectangle(cell.Right - pad - textWidth, cell.Y, textWidth, cell.Height);
            TextRenderer.DrawText(g, $"{percent}%", e.CellStyle?.Font ?? gridQueue.Font, textArea,
                Theme.TextSecondary, TextFormatFlags.Right | TextFormatFlags.VerticalCenter);

            e.Handled = true;
        }

        // 상태 글자에 색을 입힙니다.
        private void gridQueue_CellFormatting(object? sender, DataGridViewCellFormattingEventArgs e)
        {
            if (e.ColumnIndex != colQueueStatus.Index || e.CellStyle is null) return;

            e.CellStyle.ForeColor = (e.Value as string) switch
            {
                "완료" => Theme.Success,
                "실패" => Theme.Danger,
                "업로드 중" => Theme.Accent,
                _ => Theme.TextSecondary,
            };
            e.CellStyle.SelectionForeColor = e.CellStyle.ForeColor;
        }

        // ───────────────────────── 기타 버튼 ─────────────────────────

        private void btnNewFolder_Click(object? sender, EventArgs e)
        {
            MessageBox.Show(this, "새 폴더 만들기는 API를 만든 뒤에 연결합니다.", "준비 중",
                MessageBoxButtons.OK, MessageBoxIcon.Information);
        }

        private async void btnRefresh_Click(object? sender, EventArgs e)
        {
            _currentFolder = null;
            _currentFolderPath = "";
            gridFiles.Rows.Clear();
            lblCurrentFolder.Text = "파일 목록";
            await LoadRootFoldersAsync();
        }

        // ───────────────────────── 도우미 ─────────────────────────

        private void SetStatus(string message) => lblStatus.Text = message;

        private static string FormatSize(long bytes)
        {
            string[] units = ["B", "KB", "MB", "GB", "TB"];
            double size = bytes;
            int unit = 0;
            while (size >= 1024 && unit < units.Length - 1)
            {
                size /= 1024;
                unit++;
            }
            return $"{size:0.#} {units[unit]}";
        }
    }
}
