using System.Security.Cryptography;
using FtpUpdater.Client.Models;
using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 메인 화면.
    ///
    ///   맨 왼쪽 : 아이콘 버튼 (탐색기 열기/닫기, 업로드 대기열 열기/닫기, 업로드 기록, 계정)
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
    ///   U+ED25 폴더, U+E898 업로드, U+E81C 기록(시계), U+E77B 사람, U+E8F4 새 폴더, U+E72C 새로고침, U+E895 동기화, U+E711 닫기(X)
    ///
    /// 폴더·파일 목록은 서버 DB에서 가져옵니다. (저장소에 직접 가지 않음)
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

        // 지금 보고 있는 폴더와 페이지 상태
        private FolderItem? _currentFolder;
        private string _currentFolderPath = "";
        private string? _lastFileName; // 마지막으로 불러온 파일 이름 (다음 페이지는 이 다음부터)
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

            List<FolderItem> folders;
            try
            {
                folders = await _api.GetChildFoldersAsync("/");
            }
            catch (ApiException ex)
            {
                lblStatus.Text = "폴더 목록을 불러오지 못했습니다: " + ex.Message;
                return;
            }

            foreach (FolderItem folder in folders)
            {
                treeFolders.Nodes.Add(CreateFolderNode(folder));
            }

            lblStatus.Text = "폴더 " + folders.Count + "개";
            if (folders.Count == 0)
            {
                lblStatus.Text = "폴더가 없습니다. 탐색기 위의 동기화 버튼으로 저장소의 파일 목록을 가져오세요.";
            }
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
            List<FolderItem> children;
            try
            {
                children = await _api.GetChildFoldersAsync(folder.Path);
            }
            catch (ApiException ex)
            {
                lblStatus.Text = "하위 폴더를 불러오지 못했습니다: " + ex.Message;
                return;
            }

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
            _currentFolderPath = _currentFolder.Path;
            _lastFileName = null;
            _hasMoreFiles = true;
            gridFiles.Rows.Clear();

            lblTab.Text = _currentFolder.Name;
            lblCurrentFolder.Text = GetFolderPathText(e.Node);

            await LoadNextFilesAsync();
        }

        /// <summary>"images  ›  product" 처럼 화면에 보여줄 경로 글자를 만듭니다.</summary>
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

            List<FileItem> files;
            try
            {
                files = await _api.GetFilesAsync(folder.Path, _lastFileName, PageSize);
            }
            catch (ApiException ex)
            {
                lblStatus.Text = "파일 목록을 불러오지 못했습니다: " + ex.Message;
                _isLoadingFiles = false;
                return;
            }

            // 불러오는 사이에 사용자가 다른 폴더를 눌렀으면, 이 결과는 버립니다.
            if (_currentFolder != folder)
            {
                _isLoadingFiles = false;
                return;
            }

            foreach (FileItem file in files)
            {
                string size = DisplayText.FileSize(file.FileSize);
                string type = Path.GetExtension(file.FileName).TrimStart('.').ToUpper();
                string modifiedAt = DisplayText.DateTime(file.ModifiedAt);
                string uploadedBy = file.UploadedBy ?? "기록 없음"; // 이 프로그램을 거치지 않고 생기거나 바뀐 파일
                gridFiles.Rows.Add(file.FileName, size, type, modifiedAt, uploadedBy);
            }

            if (files.Count > 0)
            {
                _lastFileName = files[files.Count - 1].FileName;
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
            lblStatus.Text = addedCount + "개 파일을 대기열에 추가했습니다. [업로드 시작]을 누르세요.";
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

        // ═════════════════════════ 업로드 실행 (기록 남기기) ═════════════════════════

        /// <summary>
        /// [업로드 시작] 버튼: 대기열에서 "대기" 상태인 파일을 하나씩 올립니다.
        /// 파일마다 서버에 "시작"과 "완료"를 알려서, 서버가 누가·언제·무엇을 올렸는지 기록합니다.
        /// </summary>
        private async void btnStartUpload_Click(object? sender, EventArgs e)
        {
            btnStartUpload.Enabled = false;
            int successCount = 0;
            int failCount = 0;

            foreach (DataGridViewRow row in gridQueue.Rows)
            {
                string status = Convert.ToString(row.Cells[colQueueStatus.Index].Value) ?? "";
                if (status != "대기")
                {
                    continue; // 이미 끝났거나 실패한 파일은 건너뜀
                }

                bool success = await UploadOneFileAsync(row);
                if (success)
                {
                    successCount++;
                }
                else
                {
                    failCount++;
                }
            }

            btnStartUpload.Enabled = true;

            // 올라간 파일이 보이도록 지금 보고 있는 폴더의 파일 목록을 다시 불러옵니다.
            if (successCount > 0)
            {
                await ReloadCurrentFolderFilesAsync();
            }
            lblStatus.Text = "업로드 끝: 성공 " + successCount + "개, 실패 " + failCount + "개";
        }

        /// <summary>지금 보고 있는 폴더의 파일 목록을 처음부터 다시 불러옵니다.</summary>
        private async Task ReloadCurrentFolderFilesAsync()
        {
            if (_currentFolder == null)
            {
                return;
            }
            _lastFileName = null;
            _hasMoreFiles = true;
            gridFiles.Rows.Clear();
            await LoadNextFilesAsync();
        }

        /// <summary>
        /// 파일 하나를 올립니다. 성공하면 true.
        ///   1) 파일 크기와 해시(SHA-256, 파일 내용의 지문)를 구합니다.
        ///   2) 서버에 "올리기 시작"을 알립니다. → 서버가 기록을 만듦 (상태: 업로드 중)
        ///   3) 파일 내용을 보냅니다. 보낼 곳은 서버가 알려줍니다.
        ///      - 운영(S3): 저장소에 직접 올리고 → 서버가 저장소에서 확인한 뒤 기록을 "완료"로 바꿈
        ///      - NAS(SFTP): 서버로 보내면 → 서버가 저장하고 해시가 맞으면 기록을 "완료"로 바꿈
        /// "완료"는 서버가 파일을 실제로 저장하고 확인한 뒤에만 됩니다.
        /// </summary>
        private async Task<bool> UploadOneFileAsync(DataGridViewRow row)
        {
            string localPath = (string)row.Tag!;
            string folderPath = Convert.ToString(row.Cells[colQueueTarget.Index].Value) ?? "/";

            // 1) 파일 크기와 해시
            SetQueueRow(row, "0%", "확인 중");
            long fileSize;
            string fileHash;
            try
            {
                fileSize = new FileInfo(localPath).Length;
                fileHash = await ComputeFileHashAsync(localPath);
            }
            catch (Exception ex)
            {
                MarkQueueRowFailed(row, "파일을 읽을 수 없습니다: " + ex.Message);
                return false;
            }

            // 2) 서버에 시작 알림 → 기록 생성
            UploadRecord record;
            try
            {
                record = await _api.StartUploadAsync(Path.GetFileName(localPath), fileSize, fileHash, folderPath);
            }
            catch (ApiException ex)
            {
                MarkQueueRowFailed(row, ex.Message);
                return false;
            }
            SetQueueRow(row, "...", "전송 중");

            // 3) 파일 내용 보내기 (S3: 저장소에 직접 / SFTP: 서버로) → 서버가 확인하고 기록을 끝냄
            try
            {
                await _api.SendFileContentAsync(record, localPath);
            }
            catch (StorageUploadException ex)
            {
                // 저장소가 거부함 (내용이 다름, 주소 만료 등): 서버는 아직 모르므로 실패를 알립니다.
                await ReportLocalFailureAsync(row, record.Id, ex.Message);
                return false;
            }
            catch (ApiException ex)
            {
                // 서버 쪽 실패(해시가 다름, SFTP 오류 등): 서버가 이미 기록을 "실패"로 남겼습니다.
                MarkQueueRowFailed(row, ex.Message);
                return false;
            }
            catch (IOException ex)
            {
                await ReportLocalFailureAsync(row, record.Id, "내 PC에서 파일을 열 수 없음: " + ex.Message);
                return false;
            }
            catch (UnauthorizedAccessException ex)
            {
                await ReportLocalFailureAsync(row, record.Id, "내 PC에서 파일을 열 권한이 없음: " + ex.Message);
                return false;
            }

            SetQueueRow(row, "100%", "완료 (" + DisplayText.UploadAction(record.Action) + ")");
            return true;
        }

        /// <summary>
        /// 내 PC 쪽 문제로 파일을 못 보냈을 때: 서버에 알려서 기록을 "실패"로 남기고, 대기열에도 실패로 표시합니다.
        /// (서버에 알리는 것까지 실패하면, 서버 기록은 "업로드 중"으로 남습니다)
        /// </summary>
        private async Task ReportLocalFailureAsync(DataGridViewRow row, long uploadId, string reason)
        {
            try
            {
                await _api.FailUploadAsync(uploadId, reason);
            }
            catch (ApiException)
            {
                // 서버에도 알리지 못함. 대기열 표시는 아래에서 합니다.
            }
            MarkQueueRowFailed(row, reason);
        }

        /// <summary>파일 내용으로 SHA-256 해시(64자리 글자)를 구합니다. 내용이 1바이트만 달라도 값이 달라집니다.</summary>
        private static async Task<string> ComputeFileHashAsync(string path)
        {
            using (FileStream stream = File.OpenRead(path))
            {
                byte[] hash = await SHA256.HashDataAsync(stream);
                return Convert.ToHexString(hash).ToLowerInvariant();
            }
        }

        private void SetQueueRow(DataGridViewRow row, string progress, string status)
        {
            row.Cells[colQueueProgress.Index].Value = progress;
            row.Cells[colQueueStatus.Index].Value = status;
        }

        /// <summary>실패로 표시하고, 상태 칸에 마우스를 올리면 이유가 보이게 합니다.</summary>
        private void MarkQueueRowFailed(DataGridViewRow row, string reason)
        {
            SetQueueRow(row, "-", "실패");
            row.Cells[colQueueStatus.Index].ToolTipText = reason;
            lblStatus.Text = "실패: " + reason;
        }

        // ═════════════════════════ 업로드 기록 보기 ═════════════════════════

        /// <summary>맨 왼쪽 시계 아이콘: 업로드 기록 창을 엽니다.</summary>
        private void btnHistory_Click(object? sender, EventArgs e)
        {
            using (var historyForm = new UploadHistoryForm(_api))
            {
                historyForm.ShowDialog(this);
            }
        }

        // ═════════════════════════ 탐색기 위쪽 작은 버튼 ═════════════════════════

        private void btnNewFolder_Click(object? sender, EventArgs e)
        {
            MessageBox.Show(this, "새 폴더 만들기는 폴더 API를 만든 뒤에 연결합니다.", "준비 중",
                MessageBoxButtons.OK, MessageBoxIcon.Information);
        }

        /// <summary>
        /// 동기화 버튼: 서버가 저장소(SFTP) 전체를 훑어서 파일 목록을 맞춥니다.
        /// 처음 쓸 때(기존 파일 가져오기)와, 파일질라 등으로 바뀐 파일을 찾을 때 씁니다.
        /// </summary>
        private async void btnSync_Click(object? sender, EventArgs e)
        {
            DialogResult answer = MessageBox.Show(this,
                "저장소 전체를 훑어서 파일 목록을 맞춥니다.\n파일이 많으면 오래 걸릴 수 있습니다. 진행할까요?",
                "저장소와 목록 맞추기", MessageBoxButtons.OKCancel, MessageBoxIcon.Question);
            if (answer != DialogResult.OK)
            {
                return;
            }

            btnSync.Enabled = false;
            lblStatus.Text = "저장소와 목록을 맞추는 중... (끝날 때까지 기다려 주세요)";
            try
            {
                SyncResult result = await _api.SyncStorageAsync();
                MessageBox.Show(this, MakeSyncResultText(result), "동기화 완료",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
            }
            catch (ApiException ex)
            {
                MessageBox.Show(this, ex.Message, "동기화 실패", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            }
            btnSync.Enabled = true;

            await ReloadEverythingAsync();
        }

        private static string MakeSyncResultText(SyncResult result)
        {
            return "폴더 " + result.FolderCount.ToString("N0") + "개, 파일 " + result.FileCount.ToString("N0") + "개를 확인했습니다.\n\n"
                + "새로 찾은 파일: " + result.AddedCount.ToString("N0") + "개\n"
                + "기록 없이 바뀐 파일: " + result.ChangedCount.ToString("N0") + "개\n"
                + "저장소에서 사라진 파일: " + result.RemovedCount.ToString("N0") + "개\n\n"
                + "걸린 시간: " + (result.ElapsedMillis / 1000.0).ToString("N1") + "초";
        }

        private async void btnRefresh_Click(object? sender, EventArgs e)
        {
            await ReloadEverythingAsync();
        }

        /// <summary>파일 목록을 비우고 폴더 트리를 처음부터 다시 불러옵니다.</summary>
        private async Task ReloadEverythingAsync()
        {
            _currentFolder = null;
            _currentFolderPath = "";
            gridFiles.Rows.Clear();
            lblTab.Text = "파일 목록";
            lblCurrentFolder.Text = "왼쪽 탐색기에서 폴더를 선택하세요.";

            await LoadTopFoldersAsync();
        }
    }
}
