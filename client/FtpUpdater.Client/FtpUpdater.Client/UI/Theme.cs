using System.Drawing.Drawing2D;
using System.Drawing.Text;
using System.Reflection;
using System.Runtime.InteropServices;

namespace FtpUpdater.Client.UI;

/// <summary>
/// 색상, 아이콘, 컨트롤 꾸미기를 한곳에 모아둔 클래스 (VS Code 같은 어두운 테마).
/// 색을 바꾸고 싶으면 아래 색상 값만 고치면 프로그램 전체에 반영됩니다.
/// </summary>
internal static class Theme
{
    // ───────── 강조색 ─────────
    public static readonly Color Accent = FromHex("#007ACC");            // 상태바, 진행률 막대
    public static readonly Color FocusBorder = FromHex("#007FD4");       // 입력칸을 눌렀을 때 테두리
    public static readonly Color ButtonBackground = FromHex("#0E639C");  // 주요 버튼
    public static readonly Color ButtonHover = FromHex("#1177BB");
    public static readonly Color ButtonPressed = FromHex("#0B5A8E");

    // ───────── 영역별 배경 ─────────
    public static readonly Color EditorBackground = FromHex("#1E1E1E");      // 가운데 (파일 목록)
    public static readonly Color SideBarBackground = FromHex("#252526");     // 왼쪽 탐색기
    public static readonly Color ActivityBarBackground = FromHex("#333333");  // 맨 왼쪽 아이콘 줄
    public static readonly Color TabBarBackground = FromHex("#252526");      // 탭 줄
    public static readonly Color MenuBackground = FromHex("#252526");        // 팝업 메뉴
    public static readonly Color InputBackground = FromHex("#3C3C3C");       // 입력칸

    // ───────── 선, 마우스 올림, 선택 ─────────
    public static readonly Color Border = FromHex("#2B2B2B");
    public static readonly Color MenuBorder = FromHex("#454545");
    public static readonly Color ToolbarHover = FromHex("#3A3D41");
    public static readonly Color ListSelection = FromHex("#04395E");
    public static readonly Color ProgressTrack = FromHex("#3C3C3C");

    // ───────── 글자 ─────────
    public static readonly Color TextPrimary = FromHex("#CCCCCC");
    public static readonly Color TextSecondary = FromHex("#9D9D9D");
    public static readonly Color TextBright = Color.White;
    public static readonly Color Success = FromHex("#89D185");
    public static readonly Color Danger = FromHex("#F48771");

    private static Color FromHex(string hex) => ColorTranslator.FromHtml(hex);

    // ───────── 아이콘 (Windows에 기본으로 들어 있는 아이콘 글꼴 사용) ─────────
    public const string GlyphExplorer = "";
    public const string GlyphUpload = "";
    public const string GlyphNewFolder = "";
    public const string GlyphRefresh = "";
    public const string GlyphAccount = "";
    public const string GlyphClose = "";

    private static readonly string IconFontName = DetectIconFont();

    private static string DetectIconFont()
    {
        using var fonts = new InstalledFontCollection();
        return fonts.Families.Any(f => f.Name == "Segoe Fluent Icons")
            ? "Segoe Fluent Icons"   // Windows 11
            : "Segoe MDL2 Assets";   // Windows 10
    }

    /// <summary>아이콘 글꼴의 글자 하나를 그림(Bitmap)으로 만듭니다.</summary>
    public static Bitmap CreateIcon(string glyph, Color color, int size)
    {
        var bitmap = new Bitmap(size, size);
        using var g = Graphics.FromImage(bitmap);
        g.TextRenderingHint = TextRenderingHint.AntiAliasGridFit;
        using var font = new Font(IconFontName, size * 0.8f, GraphicsUnit.Pixel);
        using var brush = new SolidBrush(color);
        using var format = new StringFormat
        {
            Alignment = StringAlignment.Center,
            LineAlignment = StringAlignment.Center,
        };
        g.DrawString(glyph, font, brush, new RectangleF(0, 0, size, size), format);
        return bitmap;
    }

    /// <summary>노란색 폴더 아이콘을 직접 그립니다.</summary>
    public static Bitmap CreateFolderIcon(int size)
    {
        var bitmap = new Bitmap(size, size);
        using var g = Graphics.FromImage(bitmap);
        g.SmoothingMode = SmoothingMode.AntiAlias;
        float s = size / 16f;

        using var back = new SolidBrush(Color.FromArgb(196, 140, 40));
        using var front = new SolidBrush(Color.FromArgb(220, 180, 90));
        using var tab = RoundedRect(new RectangleF(1 * s, 2.5f * s, 6 * s, 3 * s), 1 * s);
        using var body = RoundedRect(new RectangleF(1 * s, 4 * s, 14 * s, 10 * s), 1.5f * s);
        using var cover = RoundedRect(new RectangleF(1 * s, 5.5f * s, 14 * s, 8.5f * s), 1.5f * s);
        g.FillPath(back, tab);
        g.FillPath(back, body);
        g.FillPath(front, cover);
        return bitmap;
    }

    /// <summary>모서리가 둥근 사각형 모양을 만듭니다.</summary>
    public static GraphicsPath RoundedRect(RectangleF r, float radius)
    {
        float d = Math.Min(radius * 2, Math.Min(r.Width, r.Height));
        var path = new GraphicsPath();
        if (d <= 0)
        {
            path.AddRectangle(r);
            return path;
        }
        path.AddArc(r.X, r.Y, d, d, 180, 90);
        path.AddArc(r.Right - d, r.Y, d, d, 270, 90);
        path.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90);
        path.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
        path.CloseFigure();
        return path;
    }

    // ───────── 창, 스크롤바를 어둡게 ─────────

    /// <summary>창 제목 표시줄을 어둡게 만듭니다 (Windows 10 20H1 이상).</summary>
    public static void UseDarkTitleBar(Form form)
    {
        void Apply()
        {
            int on = 1;
            DwmSetWindowAttribute(form.Handle, DWMWA_USE_IMMERSIVE_DARK_MODE, ref on, sizeof(int));
        }
        if (form.IsHandleCreated) Apply();
        form.HandleCreated += (_, _) => Apply();
    }

    /// <summary>컨트롤과 그 안의 스크롤바를 어두운 Windows 테마로 그리게 합니다.</summary>
    public static void UseDarkScrollBars(Control control)
    {
        void Apply()
        {
            SetWindowTheme(control.Handle, "DarkMode_Explorer", null);
            foreach (Control child in control.Controls)
            {
                if (child is ScrollBar) SetWindowTheme(child.Handle, "DarkMode_Explorer", null);
            }
        }
        if (control.IsHandleCreated) Apply();
        control.HandleCreated += (_, _) => Apply();
    }

    // ───────── 컨트롤 꾸미기 ─────────

    public static void StyleToolStrip(ToolStrip strip, Color background)
    {
        strip.Renderer = new ModernToolStripRenderer();
        strip.BackColor = background;
        strip.ForeColor = TextPrimary;
        strip.GripStyle = ToolStripGripStyle.Hidden;
    }

    public static void StyleStatusStrip(StatusStrip strip)
    {
        strip.Renderer = new ModernToolStripRenderer();
        strip.BackColor = Accent;
        strip.ForeColor = TextBright;
        strip.SizingGrip = false;
        strip.Padding = new Padding(strip.LogicalToDeviceUnits(6), 0, strip.LogicalToDeviceUnits(6), 0);
    }

    public static void StyleMenu(ContextMenuStrip menu)
    {
        menu.Renderer = new ModernToolStripRenderer();
        menu.BackColor = MenuBackground;
        menu.ForeColor = TextPrimary;
        menu.ShowImageMargin = false;
    }

    public static void StyleGrid(DataGridView grid)
    {
        grid.BorderStyle = BorderStyle.None;
        grid.BackgroundColor = EditorBackground;
        grid.GridColor = Border;
        grid.CellBorderStyle = DataGridViewCellBorderStyle.None;
        grid.EnableHeadersVisualStyles = false;
        grid.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
        grid.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
        grid.ColumnHeadersHeight = grid.LogicalToDeviceUnits(28);

        var header = grid.ColumnHeadersDefaultCellStyle;
        header.BackColor = EditorBackground;
        header.ForeColor = TextSecondary;
        header.SelectionBackColor = EditorBackground;
        header.SelectionForeColor = TextSecondary;
        header.WrapMode = DataGridViewTriState.False; // 머리글이 두 줄로 꺾이지 않게
        header.Padding = new Padding(grid.LogicalToDeviceUnits(10), 0, grid.LogicalToDeviceUnits(10), 0);

        var cell = grid.DefaultCellStyle;
        cell.BackColor = EditorBackground;
        cell.ForeColor = TextPrimary;
        cell.SelectionBackColor = ListSelection;
        cell.SelectionForeColor = TextBright;
        cell.Padding = new Padding(grid.LogicalToDeviceUnits(10), 0, grid.LogicalToDeviceUnits(10), 0);

        grid.RowTemplate.Height = grid.LogicalToDeviceUnits(26);

        // 스크롤할 때 화면 깜빡임을 줄입니다.
        typeof(DataGridView)
            .GetProperty("DoubleBuffered", BindingFlags.Instance | BindingFlags.NonPublic)?
            .SetValue(grid, true);

        UseDarkScrollBars(grid);
    }

    public static void StyleTree(TreeView tree)
    {
        tree.BorderStyle = BorderStyle.None;
        tree.BackColor = SideBarBackground;
        tree.ForeColor = TextPrimary;
        tree.ShowLines = false;
        tree.FullRowSelect = true;
        tree.ItemHeight = tree.LogicalToDeviceUnits(24);
        tree.Indent = tree.LogicalToDeviceUnits(14);

        // 어두운 탐색기 모양 (펼침 화살표, 선택 표시, 스크롤바까지 어둡게)
        UseDarkScrollBars(tree);
    }

    /// <summary>
    /// 입력칸 꾸미기: 패널 안에 테두리 없는 TextBox를 넣고, 패널에 테두리를 그립니다.
    /// 입력칸을 누르고 있으면 테두리가 파란색으로 바뀝니다.
    /// </summary>
    public static void StyleInputBox(Panel panel, TextBox textBox)
    {
        panel.BackColor = InputBackground;
        textBox.BackColor = InputBackground;
        textBox.ForeColor = TextPrimary;

        panel.Paint += (_, e) =>
        {
            bool focused = textBox.Focused;
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            var rect = new RectangleF(0.5f, 0.5f, panel.Width - 1, panel.Height - 1);
            using var path = RoundedRect(rect, panel.LogicalToDeviceUnits(2));
            using var pen = new Pen(focused ? FocusBorder : InputBackground);
            e.Graphics.DrawPath(pen, path);
        };
        textBox.Enter += (_, _) => panel.Invalidate();
        textBox.Leave += (_, _) => panel.Invalidate();
        panel.Click += (_, _) => textBox.Focus();
    }

    public static void StylePrimaryButton(Button button)
    {
        button.FlatStyle = FlatStyle.Flat;
        button.FlatAppearance.BorderSize = 0;
        button.BackColor = ButtonBackground;
        button.ForeColor = TextBright;
        button.FlatAppearance.MouseOverBackColor = ButtonHover;
        button.FlatAppearance.MouseDownBackColor = ButtonPressed;
    }

    /// <summary>목록이 비었을 때 가운데에 안내 문구를 그립니다.</summary>
    public static void DrawEmptyMessage(Graphics g, DataGridView grid, string message)
    {
        int top = grid.ColumnHeadersVisible ? grid.ColumnHeadersHeight : 0;
        var area = new Rectangle(0, top, grid.ClientSize.Width, grid.ClientSize.Height - top);
        TextRenderer.DrawText(g, message, grid.Font, area, TextSecondary,
            TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.WordBreak);
    }

    // ───────── Windows 기능 호출 ─────────

    private const int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;

    [DllImport("dwmapi.dll")]
    private static extern int DwmSetWindowAttribute(IntPtr hwnd, int attribute, ref int value, int size);

    [DllImport("uxtheme.dll", CharSet = CharSet.Unicode)]
    private static extern int SetWindowTheme(IntPtr hWnd, string pszSubAppName, string? pszSubIdList);
}
