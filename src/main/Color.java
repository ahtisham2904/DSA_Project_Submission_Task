package main;

public class Color {

    // ── ANSI escape codes ──────────────────────────────────────────────────
    public static final String RESET   = "\u001B[0m";
    public static final String BOLD    = "\u001B[1m";
    public static final String DIM     = "\u001B[2m";

    // Text colors
    public static final String BLACK   = "\u001B[30m";
    public static final String RED     = "\u001B[31m";
    public static final String GREEN   = "\u001B[32m";
    public static final String YELLOW  = "\u001B[33m";
    public static final String BLUE    = "\u001B[34m";
    public static final String PURPLE  = "\u001B[35m";
    public static final String CYAN    = "\u001B[36m";
    public static final String WHITE   = "\u001B[37m";

    // Bright variants
    public static final String BRIGHT_RED    = "\u001B[91m";
    public static final String BRIGHT_GREEN  = "\u001B[92m";
    public static final String BRIGHT_YELLOW = "\u001B[93m";
    public static final String BRIGHT_BLUE   = "\u001B[94m";
    public static final String BRIGHT_CYAN   = "\u001B[96m";
    public static final String BRIGHT_WHITE  = "\u001B[97m";

    // Background colors
    public static final String BG_RED    = "\u001B[41m";
    public static final String BG_GREEN  = "\u001B[42m";
    public static final String BG_BLUE   = "\u001B[44m";
    public static final String BG_CYAN   = "\u001B[46m";

    // ── Convenience methods ────────────────────────────────────────────────
    public static String red(String s)         { return RED    + s + RESET; }
    public static String green(String s)       { return GREEN  + s + RESET; }
    public static String yellow(String s)      { return YELLOW + s + RESET; }
    public static String blue(String s)        { return BLUE   + s + RESET; }
    public static String cyan(String s)        { return CYAN   + s + RESET; }
    public static String purple(String s)      { return PURPLE + s + RESET; }
    public static String white(String s)       { return WHITE  + s + RESET; }
    public static String bold(String s)        { return BOLD   + s + RESET; }
    public static String dim(String s)         { return DIM    + s + RESET; }
    public static String brightGreen(String s) { return BRIGHT_GREEN  + s + RESET; }
    public static String brightCyan(String s)  { return BRIGHT_CYAN   + s + RESET; }
    public static String brightYellow(String s){ return BRIGHT_YELLOW + s + RESET; }
    public static String brightRed(String s)   { return BRIGHT_RED    + s + RESET; }
    public static String success(String s)     { return BRIGHT_GREEN  + "  " + s + RESET; }
    public static String error(String s)       { return BRIGHT_RED    + "  Error: " + s + RESET; }
    public static String hint(String s)        { return DIM + YELLOW  + "  Hint:  " + s + RESET; }
    public static String info(String s)        { return DIM           + "  " + s + RESET; }
}