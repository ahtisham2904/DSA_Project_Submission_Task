package gui;

import javafx.scene.Scene;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ThemeManager {

    public enum Theme { DARK, LIGHT }
    private static Theme current = Theme.DARK;

    // ── Dark theme ─────────────────────────────────────────────────────────
    private static final String DARK = """
        .root {
            -fx-base: #1a1a2e;
            -fx-background: #1a1a2e;
            -fx-font-family: 'Segoe UI', 'Arial', sans-serif;
        }
        /* Title bar */
        .title-bar {
            -fx-background-color: #0f0f1a;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 0 0 1 0;
            -fx-padding: 9 14 9 14;
        }
        /* Sidebar */
        .sidebar {
            -fx-background-color: #0f0f1a;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 0 1 0 0;
            -fx-pref-width: 190px;
        }
        .sidebar-label {
            -fx-text-fill: #444466;
            -fx-font-size: 10px;
            -fx-font-weight: bold;
            -fx-padding: 2 4 4 4;
        }
        .db-item {
            -fx-background-color: transparent;
            -fx-text-fill: #888899;
            -fx-font-size: 12px;
            -fx-padding: 5 8 5 8;
            -fx-cursor: hand;
            -fx-background-radius: 6;
            -fx-alignment: center-left;
            -fx-graphic-text-gap: 7;
        }
        .db-item:hover {
            -fx-background-color: #1a1a2e;
            -fx-text-fill: #ccccdd;
        }
        .db-item-active {
            -fx-background-color: #1e3a5f;
            -fx-text-fill: #64b5f6;
            -fx-font-size: 12px;
            -fx-font-weight: bold;
            -fx-padding: 5 8 5 8;
            -fx-cursor: hand;
            -fx-background-radius: 6;
            -fx-alignment: center-left;
            -fx-graphic-text-gap: 7;
        }
        .table-item {
            -fx-background-color: transparent;
            -fx-text-fill: #555577;
            -fx-font-size: 11px;
            -fx-padding: 3 8 3 26;
            -fx-cursor: hand;
            -fx-background-radius: 4;
            -fx-alignment: center-left;
            -fx-graphic-text-gap: 6;
        }
        .table-item:hover {
            -fx-background-color: #1a1a2e;
            -fx-text-fill: #8888aa;
        }
        .sidebar-divider {
            -fx-background-color: #2a2a3e;
            -fx-pref-height: 1;
            -fx-max-height: 1;
        }
        .quick-action {
            -fx-background-color: transparent;
            -fx-text-fill: #777799;
            -fx-font-size: 12px;
            -fx-padding: 5 8 5 8;
            -fx-cursor: hand;
            -fx-background-radius: 6;
            -fx-alignment: center-left;
            -fx-graphic-text-gap: 7;
        }
        .quick-action:hover {
            -fx-background-color: #1a1a2e;
            -fx-text-fill: #aaaacc;
        }
        .stats-label {
            -fx-text-fill: #444466;
            -fx-font-size: 11px;
            -fx-padding: 2 4 2 4;
        }
        /* Toolbar */
        .toolbar {
            -fx-background-color: #0f0f1a;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 0 0 1 0;
            -fx-padding: 7 10 7 10;
            -fx-spacing: 6;
        }
        .btn-run {
            -fx-background-color: #1e3a5f;
            -fx-text-fill: #64b5f6;
            -fx-border-color: #2196f3;
            -fx-border-width: 1;
            -fx-border-radius: 6;
            -fx-background-radius: 6;
            -fx-font-size: 12px;
            -fx-font-weight: bold;
            -fx-padding: 5 14 5 14;
            -fx-cursor: hand;
            -fx-graphic-text-gap: 5;
        }
        .btn-run:hover { -fx-background-color: #2a4a6f; }
        .btn-run:pressed { -fx-background-color: #0e2a4f; }
        .btn-tool {
            -fx-background-color: #1e1e2e;
            -fx-text-fill: #888899;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 1;
            -fx-border-radius: 6;
            -fx-background-radius: 6;
            -fx-font-size: 12px;
            -fx-padding: 5 10 5 10;
            -fx-cursor: hand;
            -fx-graphic-text-gap: 5;
        }
        .btn-tool:hover { -fx-background-color: #2a2a3e; -fx-text-fill: #aaaacc; }
        .btn-tool:pressed { -fx-background-color: #0f0f1a; }
        .db-badge {
            -fx-background-color: #1e3a5f;
            -fx-text-fill: #64b5f6;
            -fx-background-radius: 10;
            -fx-padding: 3 10 3 10;
            -fx-font-size: 11px;
        }
        .theme-btn {
            -fx-background-color: #1e1e2e;
            -fx-text-fill: #666688;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 1;
            -fx-border-radius: 12;
            -fx-background-radius: 12;
            -fx-font-size: 11px;
            -fx-padding: 3 10 3 10;
            -fx-cursor: hand;
        }
        .theme-btn:hover { -fx-background-color: #2a2a3e; }
        /* App title */
        .app-title {
            -fx-text-fill: #64b5f6;
            -fx-font-size: 14px;
            -fx-font-weight: bold;
        }
        /* Editor */
        .editor-wrap {
            -fx-background-color: #12122a;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 0 0 1 0;
        }
        .line-numbers {
            -fx-background-color: #0f0f1a;
            -fx-text-fill: #333355;
            -fx-font-family: 'Consolas', 'Courier New', monospace;
            -fx-font-size: 12px;
            -fx-padding: 12 8 12 8;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 0 1 0 0;
            -fx-min-width: 36px;
            -fx-pref-width: 36px;
            -fx-alignment: top-right;
        }
        .sql-editor {
            -fx-background-color: #12122a;
            -fx-text-fill: #e0e0e0;
            -fx-font-family: 'Consolas', 'Courier New', monospace;
            -fx-font-size: 13px;
            -fx-padding: 12 12 12 12;
            -fx-border-width: 0;
            -fx-focus-color: transparent;
            -fx-faint-focus-color: transparent;
            -fx-highlight-fill: #1e3a5f;
            -fx-prompt-text-fill: #333355;
        }
        /* Tabs */
        .main-tabs {
            -fx-background-color: #0f0f1a;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 0 0 1 0;
        }
        .main-tabs .tab-header-area {
            -fx-background-color: #0f0f1a;
        }
        .main-tabs .tab-header-background {
            -fx-background-color: #0f0f1a;
        }
        .main-tabs .tab {
            -fx-background-color: transparent;
            -fx-padding: 6 16 6 16;
        }
        .main-tabs .tab:selected {
            -fx-background-color: transparent;
        }
        .main-tabs .tab .tab-label {
            -fx-text-fill: #555577;
            -fx-font-size: 12px;
        }
        .main-tabs .tab:selected .tab-label {
            -fx-text-fill: #64b5f6;
            -fx-font-weight: bold;
        }
        .main-tabs .tab-header-area .tab-header-background {
            -fx-border-color: transparent;
        }
        /* Content area */
        .content-area {
            -fx-background-color: #1a1a2e;
            -fx-padding: 12;
        }
        /* Result table */
        .result-table {
            -fx-background-color: #1a1a2e;
            -fx-table-cell-border-color: #2a2a3e;
            -fx-border-color: transparent;
        }
        .result-table .column-header-background {
            -fx-background-color: #12122a;
        }
        .result-table .column-header {
            -fx-background-color: #12122a;
            -fx-border-color: #2a2a3e;
        }
        .result-table .column-header .label {
            -fx-text-fill: #64b5f6;
            -fx-font-size: 11px;
            -fx-font-weight: bold;
            -fx-alignment: center-left;
        }
        .result-table .table-row-cell {
            -fx-background-color: #1a1a2e;
            -fx-border-color: #2a2a3e;
        }
        .result-table .table-row-cell:odd {
            -fx-background-color: #15152a;
        }
        .result-table .table-row-cell:selected {
            -fx-background-color: #1e3a5f;
        }
        .result-table .table-cell {
            -fx-text-fill: #ccccdd;
            -fx-font-size: 12px;
            -fx-font-family: 'Consolas', 'Courier New', monospace;
            -fx-padding: 5 10 5 10;
        }
        .result-table .scroll-bar {
            -fx-background-color: #12122a;
        }
        .rows-label {
            -fx-text-fill: #444466;
            -fx-font-size: 11px;
            -fx-padding: 5 0 0 0;
        }
        .no-rows-label {
            -fx-text-fill: #444466;
            -fx-font-size: 12px;
            -fx-padding: 20;
        }
        /* Status bar */
        .status-bar {
            -fx-background-color: #0f0f1a;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 1 0 0 0;
            -fx-padding: 4 12 4 12;
        }
        .status-ok  { -fx-text-fill: #66bb6a; -fx-font-size: 11px; }
        .status-err { -fx-text-fill: #ef5350; -fx-font-size: 11px; }
        .status-dim { -fx-text-fill: #444466; -fx-font-size: 11px; }
        /* Explain steps */
        .explain-step {
            -fx-background-color: #12122a;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 1;
            -fx-background-radius: 6;
            -fx-border-radius: 6;
            -fx-padding: 8 10 8 10;
        }
        .step-num-circle {
            -fx-background-color: #1e3a5f;
            -fx-text-fill: #64b5f6;
            -fx-background-radius: 11;
            -fx-font-size: 10px;
            -fx-font-weight: bold;
            -fx-min-width: 22;
            -fx-min-height: 22;
            -fx-max-width: 22;
            -fx-max-height: 22;
            -fx-alignment: center;
        }
        .step-label { -fx-text-fill: #aaaacc; -fx-font-size: 12px; }
        .badge-ok {
            -fx-background-color: #1b5e20;
            -fx-text-fill: #a5d6a7;
            -fx-background-radius: 10;
            -fx-padding: 2 8 2 8;
            -fx-font-size: 10px;
        }
        .badge-warn {
            -fx-background-color: #4a2600;
            -fx-text-fill: #ffb74d;
            -fx-background-radius: 10;
            -fx-padding: 2 8 2 8;
            -fx-font-size: 10px;
        }
        .step-time { -fx-text-fill: #444466; -fx-font-size: 10px; }
        /* Error box */
        .error-box {
            -fx-background-color: #2a0000;
            -fx-border-color: #c62828;
            -fx-border-width: 0 0 0 3;
            -fx-padding: 10;
            -fx-background-radius: 4;
        }
        .error-msg   { -fx-text-fill: #ef5350; -fx-font-size: 12px; -fx-wrap-text: true; }
        .hint-msg    { -fx-text-fill: #ffb74d; -fx-font-size: 11px; -fx-wrap-text: true; }
        /* Forms */
        .form-label {
            -fx-text-fill: #666688;
            -fx-font-size: 11px;
        }
        .form-input {
            -fx-background-color: #0f0f1a;
            -fx-text-fill: #e0e0e0;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 1;
            -fx-border-radius: 6;
            -fx-background-radius: 6;
            -fx-font-size: 12px;
            -fx-padding: 6 8 6 8;
            -fx-prompt-text-fill: #333355;
        }
        .form-input:focused {
            -fx-border-color: #2196f3;
        }
        .form-combo {
            -fx-background-color: #0f0f1a;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 1;
            -fx-border-radius: 6;
            -fx-background-radius: 6;
            -fx-font-size: 12px;
        }
        .form-combo .list-cell { -fx-text-fill: #e0e0e0; -fx-background-color: #0f0f1a; }
        .form-section-title {
            -fx-text-fill: #64b5f6;
            -fx-font-size: 13px;
            -fx-font-weight: bold;
        }
        /* History */
        .history-item {
            -fx-background-color: #12122a;
            -fx-text-fill: #888899;
            -fx-font-size: 12px;
            -fx-font-family: 'Consolas', 'Courier New', monospace;
            -fx-border-color: #2a2a3e;
            -fx-border-width: 1;
            -fx-border-radius: 6;
            -fx-background-radius: 6;
            -fx-padding: 6 10 6 10;
            -fx-cursor: hand;
            -fx-alignment: center-left;
            -fx-max-width: infinity;
        }
        .history-item:hover {
            -fx-background-color: #1e1e2e;
            -fx-text-fill: #aaaacc;
        }
        /* Scrollbar */
        .scroll-bar:vertical { -fx-background-color: #0f0f1a; }
        .scroll-bar:vertical .thumb { -fx-background-color: #2a2a3e; -fx-background-radius: 4; }
        .scroll-bar:vertical .track { -fx-background-color: transparent; }
        .scroll-bar:vertical .increment-button,
        .scroll-bar:vertical .decrement-button { -fx-background-color: transparent; -fx-padding: 0; }
        """;

    // ── Light theme ────────────────────────────────────────────────────────
    private static final String LIGHT = """
        .root {
            -fx-base: #f8f9fa;
            -fx-background: #f8f9fa;
            -fx-font-family: 'Segoe UI', 'Arial', sans-serif;
        }
        .title-bar {
            -fx-background-color: #ffffff;
            -fx-border-color: #dee2e6;
            -fx-border-width: 0 0 1 0;
            -fx-padding: 9 14 9 14;
        }
        .sidebar {
            -fx-background-color: #ffffff;
            -fx-border-color: #dee2e6;
            -fx-border-width: 0 1 0 0;
            -fx-pref-width: 190px;
        }
        .sidebar-label {
            -fx-text-fill: #aaaaaa;
            -fx-font-size: 10px;
            -fx-font-weight: bold;
            -fx-padding: 2 4 4 4;
        }
        .db-item {
            -fx-background-color: transparent;
            -fx-text-fill: #666666;
            -fx-font-size: 12px;
            -fx-padding: 5 8 5 8;
            -fx-cursor: hand;
            -fx-background-radius: 6;
            -fx-alignment: center-left;
            -fx-graphic-text-gap: 7;
        }
        .db-item:hover { -fx-background-color: #f0f0f0; -fx-text-fill: #333333; }
        .db-item-active {
            -fx-background-color: #e3f2fd;
            -fx-text-fill: #1565c0;
            -fx-font-size: 12px;
            -fx-font-weight: bold;
            -fx-padding: 5 8 5 8;
            -fx-cursor: hand;
            -fx-background-radius: 6;
            -fx-alignment: center-left;
            -fx-graphic-text-gap: 7;
        }
        .table-item {
            -fx-background-color: transparent;
            -fx-text-fill: #aaaaaa;
            -fx-font-size: 11px;
            -fx-padding: 3 8 3 26;
            -fx-cursor: hand;
            -fx-background-radius: 4;
            -fx-alignment: center-left;
            -fx-graphic-text-gap: 6;
        }
        .table-item:hover { -fx-background-color: #f0f0f0; -fx-text-fill: #555555; }
        .sidebar-divider { -fx-background-color: #dee2e6; -fx-pref-height: 1; -fx-max-height: 1; }
        .quick-action {
            -fx-background-color: transparent;
            -fx-text-fill: #888888;
            -fx-font-size: 12px;
            -fx-padding: 5 8 5 8;
            -fx-cursor: hand;
            -fx-background-radius: 6;
            -fx-alignment: center-left;
            -fx-graphic-text-gap: 7;
        }
        .quick-action:hover { -fx-background-color: #f0f0f0; -fx-text-fill: #333333; }
        .stats-label { -fx-text-fill: #aaaaaa; -fx-font-size: 11px; -fx-padding: 2 4 2 4; }
        .toolbar {
            -fx-background-color: #ffffff;
            -fx-border-color: #dee2e6;
            -fx-border-width: 0 0 1 0;
            -fx-padding: 7 10 7 10;
            -fx-spacing: 6;
        }
        .btn-run {
            -fx-background-color: #e3f2fd;
            -fx-text-fill: #1565c0;
            -fx-border-color: #1976d2;
            -fx-border-width: 1;
            -fx-border-radius: 6;
            -fx-background-radius: 6;
            -fx-font-size: 12px;
            -fx-font-weight: bold;
            -fx-padding: 5 14 5 14;
            -fx-cursor: hand;
            -fx-graphic-text-gap: 5;
        }
        .btn-run:hover { -fx-background-color: #bbdefb; }
        .btn-run:pressed { -fx-background-color: #90caf9; }
        .btn-tool {
            -fx-background-color: #f8f9fa;
            -fx-text-fill: #555555;
            -fx-border-color: #cccccc;
            -fx-border-width: 1;
            -fx-border-radius: 6;
            -fx-background-radius: 6;
            -fx-font-size: 12px;
            -fx-padding: 5 10 5 10;
            -fx-cursor: hand;
            -fx-graphic-text-gap: 5;
        }
        .btn-tool:hover { -fx-background-color: #e9ecef; }
        .db-badge {
            -fx-background-color: #e3f2fd;
            -fx-text-fill: #1565c0;
            -fx-background-radius: 10;
            -fx-padding: 3 10 3 10;
            -fx-font-size: 11px;
        }
        .theme-btn {
            -fx-background-color: #f0f0f0;
            -fx-text-fill: #555555;
            -fx-border-color: #cccccc;
            -fx-border-width: 1;
            -fx-border-radius: 12;
            -fx-background-radius: 12;
            -fx-font-size: 11px;
            -fx-padding: 3 10 3 10;
            -fx-cursor: hand;
        }
        .theme-btn:hover { -fx-background-color: #e0e0e0; }
        .app-title { -fx-text-fill: #1565c0; -fx-font-size: 14px; -fx-font-weight: bold; }
        .editor-wrap { -fx-background-color: #ffffff; -fx-border-color: #dee2e6; -fx-border-width: 0 0 1 0; }
        .line-numbers {
            -fx-background-color: #f8f9fa;
            -fx-text-fill: #cccccc;
            -fx-font-family: 'Consolas', 'Courier New', monospace;
            -fx-font-size: 12px;
            -fx-padding: 12 8 12 8;
            -fx-border-color: #dee2e6;
            -fx-border-width: 0 1 0 0;
            -fx-min-width: 36px;
            -fx-pref-width: 36px;
            -fx-alignment: top-right;
        }
        .sql-editor {
            -fx-background-color: #ffffff;
            -fx-text-fill: #1a1a2e;
            -fx-font-family: 'Consolas', 'Courier New', monospace;
            -fx-font-size: 13px;
            -fx-padding: 12;
            -fx-border-width: 0;
            -fx-focus-color: transparent;
            -fx-faint-focus-color: transparent;
            -fx-highlight-fill: #bbdefb;
            -fx-prompt-text-fill: #cccccc;
        }
        .main-tabs { -fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-width: 0 0 1 0; }
        .main-tabs .tab-header-area { -fx-background-color: #f8f9fa; }
        .main-tabs .tab-header-background { -fx-background-color: #f8f9fa; }
        .main-tabs .tab { -fx-background-color: transparent; -fx-padding: 6 16 6 16; }
        .main-tabs .tab:selected { -fx-background-color: transparent; }
        .main-tabs .tab .tab-label { -fx-text-fill: #aaaaaa; -fx-font-size: 12px; }
        .main-tabs .tab:selected .tab-label { -fx-text-fill: #1565c0; -fx-font-weight: bold; }
        .content-area { -fx-background-color: #f8f9fa; -fx-padding: 12; }
        .result-table { -fx-background-color: #f8f9fa; -fx-table-cell-border-color: #f0f0f0; -fx-border-color: transparent; }
        .result-table .column-header-background { -fx-background-color: #e3f2fd; }
        .result-table .column-header { -fx-background-color: #e3f2fd; -fx-border-color: #dee2e6; }
        .result-table .column-header .label { -fx-text-fill: #1565c0; -fx-font-size: 11px; -fx-font-weight: bold; -fx-alignment: center-left; }
        .result-table .table-row-cell { -fx-background-color: #ffffff; -fx-border-color: #f0f0f0; }
        .result-table .table-row-cell:odd { -fx-background-color: #f8f9fa; }
        .result-table .table-row-cell:selected { -fx-background-color: #bbdefb; }
        .result-table .table-cell { -fx-text-fill: #333333; -fx-font-size: 12px; -fx-font-family: 'Consolas', 'Courier New', monospace; -fx-padding: 5 10 5 10; }
        .rows-label { -fx-text-fill: #aaaaaa; -fx-font-size: 11px; -fx-padding: 5 0 0 0; }
        .no-rows-label { -fx-text-fill: #aaaaaa; -fx-font-size: 12px; -fx-padding: 20; }
        .status-bar { -fx-background-color: #ffffff; -fx-border-color: #dee2e6; -fx-border-width: 1 0 0 0; -fx-padding: 4 12 4 12; }
        .status-ok  { -fx-text-fill: #2e7d32; -fx-font-size: 11px; }
        .status-err { -fx-text-fill: #c62828; -fx-font-size: 11px; }
        .status-dim { -fx-text-fill: #aaaaaa; -fx-font-size: 11px; }
        .explain-step { -fx-background-color: #ffffff; -fx-border-color: #dee2e6; -fx-border-width: 1; -fx-background-radius: 6; -fx-border-radius: 6; -fx-padding: 8 10 8 10; }
        .step-num-circle { -fx-background-color: #e3f2fd; -fx-text-fill: #1565c0; -fx-background-radius: 11; -fx-font-size: 10px; -fx-font-weight: bold; -fx-min-width: 22; -fx-min-height: 22; -fx-max-width: 22; -fx-max-height: 22; -fx-alignment: center; }
        .step-label { -fx-text-fill: #333333; -fx-font-size: 12px; }
        .badge-ok { -fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32; -fx-background-radius: 10; -fx-padding: 2 8 2 8; -fx-font-size: 10px; }
        .badge-warn { -fx-background-color: #fff3e0; -fx-text-fill: #e65100; -fx-background-radius: 10; -fx-padding: 2 8 2 8; -fx-font-size: 10px; }
        .step-time { -fx-text-fill: #aaaaaa; -fx-font-size: 10px; }
        .error-box { -fx-background-color: #ffebee; -fx-border-color: #ef9a9a; -fx-border-width: 0 0 0 3; -fx-padding: 10; -fx-background-radius: 4; }
        .error-msg { -fx-text-fill: #c62828; -fx-font-size: 12px; -fx-wrap-text: true; }
        .hint-msg  { -fx-text-fill: #e65100; -fx-font-size: 11px; -fx-wrap-text: true; }
        .form-label { -fx-text-fill: #666666; -fx-font-size: 11px; }
        .form-input { -fx-background-color: #ffffff; -fx-text-fill: #1a1a2e; -fx-border-color: #cccccc; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-font-size: 12px; -fx-padding: 6 8 6 8; -fx-prompt-text-fill: #cccccc; }
        .form-input:focused { -fx-border-color: #1976d2; }
        .form-combo { -fx-background-color: #ffffff; -fx-border-color: #cccccc; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-font-size: 12px; }
        .form-section-title { -fx-text-fill: #1565c0; -fx-font-size: 13px; -fx-font-weight: bold; }
        .history-item { -fx-background-color: #ffffff; -fx-text-fill: #666666; -fx-font-size: 12px; -fx-font-family: 'Consolas', 'Courier New', monospace; -fx-border-color: #dee2e6; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 6 10 6 10; -fx-cursor: hand; -fx-alignment: center-left; -fx-max-width: infinity; }
        .history-item:hover { -fx-background-color: #f0f0f0; -fx-text-fill: #111111; }
        .stats-label { -fx-text-fill: #aaaaaa; -fx-font-size: 11px; }
        """;

    // ── API ────────────────────────────────────────────────────────────────
    public static void apply(Scene scene) {
        scene.getStylesheets().clear();
        try {
            Path tmp = Files.createTempFile("minisql_theme_", ".css");
            Files.writeString(tmp, current == Theme.DARK ? DARK : LIGHT);
            tmp.toFile().deleteOnExit();
            scene.getStylesheets().add(tmp.toUri().toString());
        } catch (IOException e) {
            System.err.println("Theme load failed: " + e.getMessage());
        }
    }

    public static void toggle(Scene scene) {
        current = (current == Theme.DARK) ? Theme.LIGHT : Theme.DARK;
        apply(scene);
    }

    public static Theme getCurrent()  { return current; }
    public static boolean isDark()    { return current == Theme.DARK; }
}