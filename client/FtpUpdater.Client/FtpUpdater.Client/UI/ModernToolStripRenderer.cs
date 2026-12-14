using System.Drawing.Drawing2D;

namespace FtpUpdater.Client.UI;

/// <summary>
/// 툴바와 상태 표시줄을 평평하고 깔끔하게 그려주는 클래스.
/// Tag가 "primary"인 버튼은 파란색으로 채워진 주요 버튼으로 그립니다.
/// </summary>
internal sealed class ModernToolStripRenderer : ToolStripProfessionalRenderer
{
    public ModernToolStripRenderer()
    {
        RoundedEdges = false;
    }

    public static bool IsPrimary(ToolStripItem item) => item.Tag is "primary";

    protected override void OnRenderToolStripBackground(ToolStripRenderEventArgs e)
    {
        using var brush = new SolidBrush(Theme.Surface);
        e.Graphics.FillRectangle(brush, e.AffectedBounds);
    }

    protected override void OnRenderToolStripBorder(ToolStripRenderEventArgs e)
    {
        using var pen = new Pen(Theme.Border);
        var r = e.ToolStrip.ClientRectangle;
        if (e.ToolStrip is StatusStrip)
            e.Graphics.DrawLine(pen, 0, 0, r.Width, 0);                       // 위쪽 선
        else
            e.Graphics.DrawLine(pen, 0, r.Height - 1, r.Width, r.Height - 1); // 아래쪽 선
    }

    protected override void OnRenderButtonBackground(ToolStripItemRenderEventArgs e)
    {
        var item = e.Item;
        Color? fill = IsPrimary(item)
            ? (item.Pressed ? Theme.AccentPressed : item.Selected ? Theme.AccentHover : Theme.Accent)
            : (item.Pressed ? Theme.Pressed : item.Selected ? Theme.Hover : null);
        if (fill is null) return;

        var g = e.Graphics;
        g.SmoothingMode = SmoothingMode.AntiAlias;
        float radius = item.Owner?.LogicalToDeviceUnits(4) ?? 4;
        using var path = Theme.RoundedRect(new RectangleF(0.5f, 0.5f, item.Width - 1, item.Height - 1), radius);
        using var brush = new SolidBrush(fill.Value);
        g.FillPath(brush, path);
    }

    protected override void OnRenderItemText(ToolStripItemTextRenderEventArgs e)
    {
        if (IsPrimary(e.Item)) e.TextColor = Color.White;
        base.OnRenderItemText(e);
    }

    protected override void OnRenderSeparator(ToolStripSeparatorRenderEventArgs e)
    {
        using var pen = new Pen(Theme.Border);
        int x = e.Item.Width / 2;
        e.Graphics.DrawLine(pen, x, 6, x, e.Item.Height - 6);
    }
}
