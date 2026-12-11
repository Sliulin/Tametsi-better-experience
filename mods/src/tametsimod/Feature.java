package tametsimod;

public enum Feature {
    REVEAL("revealChord", "数字格一键展开"),
    FLAG("flagChord", "数字格自动插旗"),
    HIGHLIGHTS("neighborHighlights", "Ctrl 高亮跳过已揭开的邻居"),
    COLUMNS("columnChord", "行列提示一键展开"),
    COLORS("colorChord", "颜色提示一键展开"),
    HINT_FLAG("hintFlagChord", "行列和颜色提示一键插旗"),
    NUMBER_HIGHLIGHTS("numberHighlights", "H 键高亮可展开或插旗的数字格（3 秒）"),
    BACKUP("autoBackup", "每次启动自动备份（最近 10 个）"),
    FLAG_ICON("flagIcon", "标记格中央显示 🚩（随格子缩放）"),
    NEIGHBOR_TOGGLE("neighborToggle", "P 键切换常驻邻居高亮");

    public final String key, label;
    Feature(String key, String label) { this.key = key; this.label = label; }
}
