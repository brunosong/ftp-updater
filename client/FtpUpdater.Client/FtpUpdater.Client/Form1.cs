using FtpUpdater.Client.Models;
using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 메인 화면.
    ///
    ///   맨 왼쪽 : 아이콘 버튼 (탐색기 열기/닫기, 업로드 대기열 열기/닫기, 계정)
    ///   왼쪽    : 폴더 트리 (탐색기)
    ///   가운데  : 선택한 폴더의 파일 목록
    ///   아래    : 업로드 대기열
    ///   맨 아래 : 상태 표시줄
    ///
    /// 화면 모양(위치, 색, 글꼴)은 Form1.Designer.cs 에 있습니다. (Visual Studio 디자이너에서 수정)
    /// 이 파일에는 "누르면 무엇을 하는지"만 있습니다.
    ///
    /// 참고: 아이콘 버튼(btnExplorer 등)은 Button 이 아니라 클릭할 수 있는 Label 입니다.
    ///   (어두운 모드에서 Button 은 테두리가 생겨서 Label 로 만들었습니다. Click 이벤트는 똑같이 씁니다)
    ///   아이콘은 그림 파일이 아니라 Windows 기본 아이콘 글꼴(Segoe MDL2 Assets)의 글자입니다.
    ///   U+ED25 폴더, U+E898 업로드, U+E77B 사람, U+E8F4 새 폴더, U+E72C 새로고침, U+E711 닫기(X)
    /// </summary>
    public partial class Form1 : Form
    {
        // 한 번에 불러올 파일 개수
        private const int PageSize = 200;

        // 아직 펼쳐보지 않은 폴더 밑에 임시로 넣어두는 노드의 글자
        private const string LoadingNodeText = "불러오는 중...";

        // 아이콘 버튼 색: 열려 있으면 흰색, 닫혀 있으면 회색
        private readonly Color _iconOnColor = Color.White;
        private readonly Color _iconOffColor = Color.FromArgb(157, 157, 157);

        private readonly ApiClient _api;

        // 지금은 가짜 데이터를 씁니다. 폴더/파일 API가 생기면 _api 로 바꿉니다.
        private readonly FakeFileData _fileData = new FakeFileData();

        // 지금 보고 있는 폴더와 페이지 상태
        private FolderItem? _currentFolder;
        private string _currentFolderPath = "";
        private long? _lastFileId;     // 마지막으로 불러온 파일 번호 (다음 페이지는 이 다음부터)
        private bool _hasMoreFiles;    // 더 불러올 파일이 남았는지
        private bool _isLoadingFiles;  // 지금 불러오는 중인지 (같은 요청을 두 번 보내지 않게)

        /// <summary>로그아웃으로 닫았는지. Program.cs 가 보고 로그인 창을 다시 띄웁니다.</summary>
        public bool LogoutRequested { get; private set; }

        public Form1(ApiClient api)
        {
            InitializeComponent();
            _api = api;
        }

        // ═════════════════════════ 화면이 처음 열릴 때 ═════════════════════════

        private async void Form1_Load(object? sender, EventArgs e)
        {
            // 상태 표시줄과 계정 메뉴에 로그인한 사용자 표시
            string userText = _api.CurrentUser!.DisplayName + " (" + _api.CurrentUser.Username + ")";
            lblStatusUser.Text = userText;
            menuUserName.Text = userText;
            lblStatusServer.Text = "서버 " + _api.BaseUrl;

            await LoadTopFoldersAsync();
        }

        // ═════════════════════════ 맨 왼쪽 아이콘 버튼 ═════════════════════════

        /// <summary>탐색기 열기/닫기</summary>
        private void btnExplorer_Click(object? sender, EventArgs e)
        {
            bool isOpen = !splitMain.Panel1Collapsed;
            splitMain.Panel1Collapsed = isOpen; // 열려 있으면 닫고, 닫혀 있으면 엶

            if (splitMain.Panel1Collapsed)
            {
                btnExplorer.ForeColor = _iconOffColor;
            }
            else
            {
                btnExplorer.ForeColor = _iconOnColor;
            }
        }

        /// <summary>업로드 대기열 열기/닫기 (대기열 오른쪽 위 X 버튼도 여기로 옵니다)</summary>
        private void btnQueue_Click(object? sender, EventArgs e)
        {
            bool isOpen = !splitRight.Panel2Collapsed;
            SetQueuePanelOpen(!isOpen);
        }

        private void SetQueuePanelOpen(bool open)
        {
            splitRight.Panel2Collapsed = !open;

            if (open)
            {
                btnQueue.ForeColor = _iconOnColor;
            }
            else
            {
                btnQueue.ForeColor = _iconOffColor;
            }
        }

        /// <summary>계정 버튼: 오른쪽에 메뉴(사용자 이름, 로그아웃)를 띄웁니다.</summary>
        private void btnAccount_Click(object? sender, EventArgs e)
        {
            accountMenu.Show(btnAccount, new Point(btnAccount.Width, 0));
        }

        private void menuLogout_Click(object? sender, EventArgs e)
        {
            LogoutRequested = true;
            Close();
        }

        // ═════════════════════════ 폴더 트리 (탐색기) ═════════════════════════

        private async Task LoadTopFoldersAsync()
        {
            lblStatus.Text = "폴더 목록을 불러오는 중...";
            treeFolders.Nodes.Clear();

            List<FolderItem> folders = await _fileData.GetChildFoldersAsync(null);
            foreach (FolderItem folder in folders)
            {
                treeFolders.Nodes.Add(CreateFolderNode(folder));
            }

            lblStatus.Text = "폴더 " + folders.Count + "개";
        }

        /// <summary>
        /// 트리에 넣을 폴더 노드를 만듭니다.
        /// 하위 폴더가 있으면 "불러오는 중..." 노드를 임시로 넣어서 펼침 표시(>)가 보이게 합니다.
        /// 진짜 하위 폴더는 사용자가 펼칠 때 불러옵니다. (처음부터 전부 불러오면 느려서)
        /// </summary>
        private TreeNode CreateFolderNode(FolderItem folder)
        {
            var node = new TreeNode();
            node.Text = folder.Name + "  (" + folder.FileCount.ToString("N0") + ")";
            node.Tag = folder; // 노드에 폴더 정보를 붙여둡니다

            if (folder.HasChildren)
            {
                node.Nodes.Add(LoadingNodeText);
            }
            return node;
        }

        /// <summary>폴더를 펼치기 직전: 아직 하위 폴더를 안 불러왔으면 불러옵니다.</summary>
        private async void treeFolders_BeforeExpand(object? sender, TreeViewCancelEventArgs e)
        {
            TreeNode? node = e.Node;
            if (node == null)
            {
                return;
            }

            bool notLoadedYet = node.Nodes.Count == 1 && node.Nodes[0].Text == LoadingNodeText;
            if (!notLoadedYet)
            {
                return;
            }

            FolderItem folder = (FolderItem)node.Tag!;
            List<FolderItem> children = await _fileData.GetChildFoldersAsync(folder.Id);

            node.Nodes.Clear(); // 임시 노드 지우기
            foreach (FolderItem child in children)
            {
                node.Nodes.Add(CreateFolderNode(child));
            }
        }

        /// <summary>폴더를 클릭했을 때: 그 폴더의 파일 목록을 처음부터 보여줍니다.</summary>
        private async void treeFolders_AfterSelect(object? sender, TreeViewEventArgs e)
        {
            if (e.Node == null || e.Node.Tag == null)
            {
                return;
            }

            _currentFolder = (FolderItem)e.Node.Tag;
            _currentFolderPath = "/" + e.Node.FullPath.Replace("\\", "/");
            _lastFileId = null;
            _hasMoreFiles = true;
            gridFiles.Rows.Clear();

            lblTab.Text = _currentFolder.Name;
            lblCurrentFolder.Text = GetFolderPathText(e.Node);

            await LoadNextFilesAsync();
        }

        /// <summary>"images  ›  product" 처럼 보여줄 경로 글자를 만듭니다.</summary>
        private string GetFolderPathText(TreeNode node)
        {
            string text = ((FolderItem)node.Tag!).Name;
            TreeNode? parent = node.Parent;
            while (parent != null)
            {
                text = ((FolderItem)parent.Tag!).Name + "  ›  " + text;
                parent = parent.Parent;
            }
            return text;
        }

        // ═════════════════════════ 파일 목록 ═════════════════════════

        /// <summary>
        /// 다음 파일 200개를 불러와 목록 아래에 붙입니다.
        /// (파일이 수십만 건이어도 한 번에 다 불러오지 않고, 스크롤할 때마다 조금씩 불러옵니다)
        /// </summary>
        private async Task LoadNextFilesAsync()
        {
            if (_currentFolder == null || _isLoadingFiles || !_hasMoreFiles)
            {
                return;
            }

            _isLoadingFiles = true;
            FolderItem folder = _currentFolder;
            lblStatus.Text = "파일 목록을 불러오는 중...";

            List<FileItem> files = await _fileData.GetFilesAsync(folder.Id, _lastFileId, PageSize);

            // 불러오는 사이에 사용자가 다른 폴더를 눌렀으면, 이 결과는 버립니다.
            if (_currentFolder != folder)
            {
                _isLoadingFiles = false;
                return;
            }

            foreach (FileItem file in files)
            {
                string size = FormatFileSize(file.Size);
                string type = Path.GetExtension(file.Name).TrimStart('.').ToUpper();
                string updatedAt = file.UpdatedAt.ToString("yyyy-MM-dd HH:mm");
                gridFiles.Rows.Add(file.Name, size, type, updatedAt);
            }

            if (files.Count > 0)
            {
                _lastFileId = files[files.Count - 1].Id;
            }
            _hasMoreFiles = files.Count == PageSize; // 꽉 차게 왔으면 더 있을 수 있음

            lblStatus.Text = gridFiles.RowCount.ToString("N0") + " / " + folder.FileCount.ToString("N0") + "건";
            if (_hasMoreFiles)
            {
                lblStatus.Text += "  ·  스크롤하면 더 불러옵니다";
            }
            _isLoadingFiles = false;
        }

        /// <summary>스크롤이 목록 바닥 근처에 오면 다음 파일들을 불러옵니다.</summary>
        private async void gridFiles_Scroll(object? sender, ScrollEventArgs e)
        {
            if (gridFiles.RowCount == 0)
            {
                return;
            }

            int lastVisibleRow = gridFiles.FirstDisplayedScrollingRowIndex + gridFiles.DisplayedRowCount(false);
            bool nearBottom = lastVisibleRow >= gridFiles.RowCount - 20;
            if (nearBottom)
            {
                await LoadNextFilesAsync();
            }
        }

        // ═════════════════════════ 업로드 대기열 ═════════════════════════

        /// <summary>[파일 업로드] 버튼: 파일 고르는 창을 띄웁니다.</summary>
        private void btnUpload_Click(object? sender, EventArgs e)
        {
            if (!CheckFolderSelected())
            {
                return;
            }

            using (var dialog = new OpenFileDialog())
            {
                dialog.Title = "업로드할 파일 선택";
                dialog.Multiselect = true;

                if (dialog.ShowDialog(this) == DialogResult.OK)
                {
                    AddFilesToQueue(dialog.FileNames);
                }
            }
        }

        /// <summary>파일을 끌어서 목록 위에 올렸을 때: 파일이면 "복사" 모양 커서를 보여줍니다.</summary>
        private void Grid_DragEnter(object? sender, DragEventArgs e)
        {
            if (e.Data != null && e.Data.GetDataPresent(DataFormats.FileDrop))
            {
                e.Effect = DragDropEffects.Copy;
            }
            else
            {
                e.Effect = DragDropEffects.None;
            }
        }

        /// <summary>파일을 목록 위에 놓았을 때: 대기열에 추가합니다.</summary>
        private void Grid_DragDrop(object? sender, DragEventArgs e)
        {
            if (!CheckFolderSelected())
            {
                return;
            }

            string[]? paths = e.Data?.GetData(DataFormats.FileDrop) as string[];
            if (paths != null)
            {
                AddFilesToQueue(paths);
            }
        }

        private void AddFilesToQueue(string[] localPaths)
        {
            int addedCount = 0;
            foreach (string path in localPaths)
            {
                // 폴더는 건너뜁니다. (폴더 통째로 올리기는 나중에)
                if (!File.Exists(path))
                {
                    continue;
                }

                int rowIndex = gridQueue.Rows.Add(Path.GetFileName(path), _currentFolderPath, "0%", "대기");
                gridQueue.Rows[rowIndex].Tag = path; // 실제로 올릴 때 쓸 내 PC 경로
                addedCount++;
            }

            SetQueuePanelOpen(true); // 대기열이 닫혀 있었으면 열어서 보여줌
            lblQueue.Text = "업로드 대기열  (" + gridQueue.RowCount + "개)";
            lblStatus.Text = addedCount + "개 파일을 대기열에 추가했습니다. (실제 업로드는 다음 단계에서 연결)";
        }

        /// <summary>폴더를 선택했는지 확인합니다. 안 했으면 안내 창을 띄웁니다.</summary>
        private bool CheckFolderSelected()
        {
            if (_currentFolder != null)
            {
                return true;
            }

            MessageBox.Show(this, "업로드할 폴더를 왼쪽 탐색기에서 먼저 선택하세요.", "알림",
                MessageBoxButtons.OK, MessageBoxIcon.Information);
            return false;
        }

        // ═════════════════════════ 탐색기 위쪽 작은 버튼 ═════════════════════════

        private void btnNewFolder_Click(object? sender, EventArgs e)
        {
            MessageBox.Show(this, "새 폴더 만들기는 폴더 API를 만든 뒤에 연결합니다.", "준비 중",
                MessageBoxButtons.OK, MessageBoxIcon.Information);
        }

        private async void btnRefresh_Click(object? sender, EventArgs e)
        {
            _currentFolder = null;
            _currentFolderPath = "";
            gridFiles.Rows.Clear();
            lblTab.Text = "파일 목록";
            lblCurrentFolder.Text = "왼쪽 탐색기에서 폴더를 선택하세요.";

            await LoadTopFoldersAsync();
        }

        // ═════════════════════════ 도우미 ═════════════════════════

        /// <summary>바이트 수를 "1.2 MB" 같은 읽기 쉬운 글자로 바꿉니다.</summary>
        private static string FormatFileSize(long bytes)
        {
            if (bytes >= 1024L * 1024 * 1024)
            {
                return (bytes / (1024.0 * 1024 * 1024)).ToString("0.#") + " GB";
            }
            if (bytes >= 1024L * 1024)
            {
                return (bytes / (1024.0 * 1024)).ToString("0.#") + " MB";
            }
            if (bytes >= 1024)
            {
                return (bytes / 1024.0).ToString("0.#") + " KB";
            }
            return bytes + " B";
        }
    }
}
