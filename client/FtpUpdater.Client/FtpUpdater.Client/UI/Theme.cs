using System.Drawing.Drawing2D;
using System.Drawing.Text;
using System.Reflection;
using System.Runtime.InteropServices;

namespace FtpUpdater.Client.UI;

/// <summary>
/// 색상, 아이콘, 컨트롤 꾸미기를 한곳에 모아둔 클래스.
/// 색을 바꾸고 싶으면 아래 색상 값만 고치면 프로그램 전체에 반영됩니다.
/// </summary>
internal static class Theme
{
    // ───────── 색상 (Windows 11 라이트 테마 느낌) ─────────
    public static readonly Color Accent = Color.FromArgb(0, 95, 184);         // 강조색 (파란색)
    public static readonly Color AccentHover = Color.FromArgb(0, 84, 166);
    public static readonly Color AccentPressed = Color.FromArgb(0, 72, 145);
    public static readonly Color AccentSoft = Color.FromArgb(224, 238, 251);  // 선택된 줄 배경
    public static readonly Color Background = Color.FromArgb(243, 244, 246);  // 창 바탕
    public static readonly Color Surface = Color.White;                       // 카드(흰 영역)
    public static readonly Color SurfaceAlt = Color.FromArgb(249, 250, 251);  // 표 머리글
    public static readonly Color Hover = Color.FromArgb(238, 240, 243);
    public static readonly Color Pressed = Color.FromArgb(226, 229, 233);
    public static readonly Color Border = Color.FromArgb(225, 228, 232);
    public static readonly Color TextPrimary = Color.FromArgb(31, 41, 55);
    public static readonly Color TextSecondary = Color.FromArgb(107, 114, 128);
    public static readonly Color Success = Color.FromArgb(22, 128, 61);
    public static readonly Color Danger = Color.FromArgb(200, 40, 40);

    // ───────── 아이콘 (Windows에 기본으로 들어 있는 아이콘 글꼴 사용) ─────────
    public const string GlyphUpload = "";
    public const string GlyphNewFolder = "";
    public const string GlyphRefresh = "";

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

        using var back = new SolidBrush(Color.FromArgb(226, 160, 40));
        using var front = new SolidBrush(Color.FromArgb(250, 199, 82));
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

    // ───────── 컨트롤 꾸미기 ─────────

    public static void StyleToolStrip(ToolStrip strip)
    {
        strip.Renderer = new ModernToolStripRenderer();
        strip.BackColor = Surface;
        strip.ForeColor = TextPrimary;
        strip.Padding = new Padding(strip.LogicalToDeviceUnits(10), strip.LogicalToDeviceUnits(8),
                                    strip.LogicalToDeviceUnits(10), strip.LogicalToDeviceUnits(8));
        foreach (ToolStripItem item in strip.Items)
        {
            item.Padding = new Padding(strip.LogicalToDeviceUnits(8), strip.LogicalToDeviceUnits(4),
                                       strip.LogicalToDeviceUnits(8), strip.LogicalToDeviceUnits(4));
            item.Margin = new Padding(0, 0, strip.LogicalToDeviceUnits(6), 0);
        }
    }

    public static void StyleStatusStrip(StatusStrip strip)
    {
        strip.Renderer = new ModernToolStripRenderer();
        strip.BackColor = Surface;
        strip.ForeColor = TextSecondary;
        strip.SizingGrip = false;
        strip.Padding = new Padding(strip.LogicalToDeviceUnits(8), 2, strip.LogicalToDeviceUnits(8), 2);
    }

    public static void StyleGrid(DataGridView grid)
    {
        grid.BorderStyle = BorderStyle.None;
        grid.BackgroundColor = Surface;
        grid.GridColor = Border;
        grid.CellBorderStyle = DataGridViewCellBorderStyle.SingleHorizontal;
        grid.EnableHeadersVisualStyles = false;
        grid.ColumnHeadersBorderStyle = DataGridViewHeaderBorderStyle.None;
        grid.ColumnHeadersHeightSizeMode = DataGridViewColumnHeadersHeightSizeMode.DisableResizing;
        grid.ColumnHeadersHeight = grid.LogicalToDeviceUnits(36);

        var header = grid.ColumnHeadersDefaultCellStyle;
        header.BackColor = SurfaceAlt;
        header.ForeColor = TextSecondary;
        header.SelectionBackColor = SurfaceAlt;
        header.SelectionForeColor = TextSecondary;
        header.Font = new Font(grid.Font, FontStyle.Bold);
        header.WrapMode = DataGridViewTriState.False; // 머리글이 두 줄로 꺾이지 않게
        header.Padding = new Padding(grid.LogicalToDeviceUnits(8), 0, grid.LogicalToDeviceUnits(8), 0);

        var cell = grid.DefaultCellStyle;
        cell.BackColor = Surface;
        cell.ForeColor = TextPrimary;
        cell.SelectionBackColor = AccentSoft;
        cell.SelectionForeColor = TextPrimary;
        cell.Padding = new Padding(grid.LogicalToDeviceUnits(8), 0, grid.LogicalToDeviceUnits(8), 0);

        grid.RowTemplate.Height = grid.LogicalToDeviceUnits(32);

        // 스크롤할 때 화면 깜빡임을 줄입니다.
        typeof(DataGridView)
            .GetProperty("DoubleBuffered", BindingFlags.Instance | BindingFlags.NonPublic)?
            .SetValue(grid, true);
    }

    public static void StyleTree(TreeView tree)
    {
        tree.BorderStyle = BorderStyle.None;
        tree.BackColor = Surface;
        tree.ForeColor = TextPrimary;
        tree.ShowLines = false;
        tree.FullRowSelect = true;
        tree.ItemHeight = tree.LogicalToDeviceUnits(30);
        tree.Indent = tree.LogicalToDeviceUnits(18);

        // 윈도우 탐색기와 같은 모양(화살표 펼침, 부드러운 선택 표시)을 씁니다.
        if (tree.IsHandleCreated) SetWindowTheme(tree.Handle, "Explorer", null);
        tree.HandleCreated += (_, _) => SetWindowTheme(tree.Handle, "Explorer", null);
    }

    /// <summary>카드 제목 줄 (예: "폴더", "업로드 대기열").</summary>
    public static void StyleHeader(Label label)
    {
        label.BackColor = Surface;
        label.ForeColor = TextPrimary;
        label.Font = new Font(label.Font.FontFamily, 10.5f, FontStyle.Bold);
        label.Height = label.LogicalToDeviceUnits(44);
        label.Padding = new Padding(label.LogicalToDeviceUnits(12), 0, 0, 0);
        label.TextAlign = ContentAlignment.MiddleLeft;
        label.Paint += (_, e) =>
        {
            using var pen = new Pen(Border);
            e.Graphics.DrawLine(pen, 0, label.Height - 1, label.Width, label.Height - 1);
        };
    }

    /// <summary>패널 안쪽 내용 둘레에 얇은 테두리를 그려 "카드"처럼 보이게 합니다.</summary>
    public static void MakeCard(Panel panel)
    {
        panel.Paint += (_, e) =>
        {
            var r = panel.DisplayRectangle;
            using var pen = new Pen(Border);
            e.Graphics.DrawRectangle(pen, r.X - 1, r.Y - 1, r.Width + 1, r.Height + 1);
        };
    }

    /// <summary>
    /// 입력칸 꾸미기: 패널 안에 테두리 없는 TextBox를 넣고, 패널에 둥근 테두리를 그립니다.
    /// 입력칸을 누르고 있으면 테두리가 파란색으로 바뀝니다.
    /// </summary>
    public static void StyleInputBox(Panel panel, TextBox textBox)
    {
        panel.BackColor = Surface;
        textBox.BackColor = Surface;
        textBox.ForeColor = TextPrimary;

        panel.Paint += (_, e) =>
        {
            bool focused = textBox.Focused;
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            float width = focused ? 2f : 1f;
            var rect = new RectangleF(width / 2, width / 2, panel.Width - width, panel.Height - width);
            using var path = RoundedRect(rect, panel.LogicalToDeviceUnits(6));
            using var pen = new Pen(focused ? Accent : Border, width);
            e.Graphics.DrawPath(pen, path);
        };
        textBox.Enter += (_, _) => panel.Invalidate();
        textBox.Leave += (_, _) => panel.Invalidate();
        panel.Click += (_, _) => textBox.Focus();
    }

    /// <summary>목록이 비었을 때 가운데에 안내 문구를 그립니다.</summary>
    public static void DrawEmptyMessage(Graphics g, DataGridView grid, string message)
    {
        int top = grid.ColumnHeadersVisible ? grid.ColumnHeadersHeight : 0;
        var area = new Rectangle(0, top, grid.ClientSize.Width, grid.ClientSize.Height - top);
        TextRenderer.DrawText(g, message, grid.Font, area, TextSecondary,
            TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.WordBreak);
    }

    [DllImport("uxtheme.dll", CharSet = CharSet.Unicode)]
    private static extern int SetWindowTheme(IntPtr hWnd, string pszSubAppName, string? pszSubIdList);
}
