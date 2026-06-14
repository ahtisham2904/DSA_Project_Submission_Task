package storage;

import domain.Column;
import domain.DataType;
import domain.Row;
import executor.ErrorHandler;

import java.io.*;
import java.util.*;

public class StorageEngine {

    private static final String ROOT_DIR = "data/";
    private String              activeDb  = null;   // null = no database selected
    private String              DATA_DIR  = ROOT_DIR;

    private final Map<String, Table> tables = new HashMap<>();

    public StorageEngine() {
        new File(ROOT_DIR).mkdirs();
    }

    public StorageEngine(String dataDir) {
        this.DATA_DIR = dataDir;
        new File(dataDir).mkdirs();
        loadAll();
    }

    // ── Database management ────────────────────────────────────────────────

    public void createDatabase(String name) {
        File dir = new File(ROOT_DIR + name.toLowerCase());
        if (dir.exists())
            throw new RuntimeException("Database '" + name + "' already exists.");
        dir.mkdirs();
        System.out.println("  Database '" + name + "' created.");
    }

    public void useDatabase(String name) {
        File dir = new File(ROOT_DIR + name.toLowerCase());
        if (!dir.exists())
            throw ErrorHandler.tableNotFound(name,
                    List.of(listDatabases()));  // reuse closest-match logic
        // Flush current database tables before switching
        saveAll();
        tables.clear();
        activeDb = name.toLowerCase();
        DATA_DIR = ROOT_DIR + activeDb + "/";
        loadAll();
        System.out.println("  Switched to database '" + name + "'.");
    }

    public void dropDatabase(String name) {
        if (!new File(ROOT_DIR + name.toLowerCase()).exists())
            throw new RuntimeException("Database '" + name + "' does not exist.");
        if (name.equalsIgnoreCase(activeDb))
            throw new RuntimeException(
                    "Cannot drop currently active database '" + name + "'. USE another database first.");
        deleteFolder(new File(ROOT_DIR + name.toLowerCase()));
        System.out.println("  Database '" + name + "' dropped.");
    }

    public String[] listDatabases() {
        File root = new File(ROOT_DIR);
        String[] dirs = root.list((f, n) -> new File(f, n).isDirectory());
        return dirs != null ? dirs : new String[0];
    }

    public String getActiveDatabase() { return activeDb; }

    // Deletes a folder and all its contents recursively
    private void deleteFolder(File folder) {
        File[] files = folder.listFiles();
        if (files != null) for (File f : files) {
            if (f.isDirectory()) deleteFolder(f);
            else f.delete();
        }
        folder.delete();
    }

    // ── Guard: require a database to be selected ───────────────────────────
    public void requireDatabase() {
        if (activeDb == null)
            throw new RuntimeException(
                    "No database selected. Use: USE <database_name>");
    }

    // ── Table management (unchanged, but guarded) ──────────────────────────

    public void createTable(String name, List<Column> columns) {
        requireDatabase();
        if (tables.containsKey(name.toLowerCase()))
            throw ErrorHandler.tableAlreadyExists(name);
        tables.put(name.toLowerCase(), new Table(name, columns));
    }

    public Table getTable(String name) {
        requireDatabase();
        Table t = tables.get(name.toLowerCase());
        if (t == null)
            throw ErrorHandler.tableNotFound(name, tables.keySet());
        return t;
    }

    public void dropTable(String name) {
        requireDatabase();
        if (!tables.containsKey(name.toLowerCase()))
            throw ErrorHandler.tableNotFound(name, tables.keySet());
        tables.remove(name.toLowerCase());
        new File(DATA_DIR + name.toLowerCase() + ".csv").delete();
    }

    public Set<String> getTableNames() { return tables.keySet(); }

    public boolean tableExists(String name) {
        return tables.containsKey(name.toLowerCase());
    }

    // ── Persistence (unchanged) ────────────────────────────────────────────

    public void save(Table table) {
        if (activeDb == null) return;   // nothing to save if no db selected
        String path = DATA_DIR + table.getName().toLowerCase() + ".csv";
        try (PrintWriter pw = new PrintWriter(new FileWriter(path))) {
            // Save full constraint info in header
            StringJoiner header = new StringJoiner(",");
            for (Column col : table.getColumns()) {
                StringBuilder colDef = new StringBuilder();
                colDef.append(col.getName())
                        .append(":").append(col.getType());
                if (col.isPrimaryKey())  colDef.append(":PK");
                if (col.isNotNull() && !col.isPrimaryKey()) colDef.append(":NN");
                if (col.isUnique()  && !col.isPrimaryKey()) colDef.append(":UQ");
                if (col.isForeignKey()) colDef.append(":FK=" + col.getReferences());
                header.add(colDef.toString());
            }
            pw.println(header);

            for (Row row : table.getAllRows()) {
                if (row == null) continue;
                StringJoiner line = new StringJoiner(",");
                for (Object val : row.getValues())
                    line.add(val == null ? "" : val.toString());
                pw.println(line);
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not save table: " + e.getMessage());
        }
    }

    public void saveAll() {
        tables.values().forEach(this::save);
    }

    private void loadAll() {
        File dir = new File(DATA_DIR);
        File[] files = dir.listFiles((d, n) -> n.endsWith(".csv"));
        if (files == null) return;

        for (File f : files) {
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String headerLine = br.readLine();
                if (headerLine == null) continue;

                // Load full constraint info from header
                List<Column> columns = new ArrayList<>();
                for (String part : headerLine.split(",")) {
                    String[] segments = part.split(":");

                    String   colName = segments[0];
                    DataType colType = segments[1].equals("INT")
                            ? DataType.INT : DataType.TEXT;

                    boolean isPK   = false;
                    boolean isNN   = false;
                    boolean isUQ   = false;
                    String  fkRef  = null;

                    for (int s = 2; s < segments.length; s++) {
                        String seg = segments[s];
                        if (seg.equals("PK"))          isPK  = true;
                        else if (seg.equals("NN"))     isNN  = true;
                        else if (seg.equals("UQ"))     isUQ  = true;
                        else if (seg.startsWith("FK=")) fkRef = seg.substring(3);
                    }

                    columns.add(new Column(colName, colType, isPK, isNN, isUQ, fkRef));
                }

                String tableName = f.getName().replace(".csv", "");
                Table  table     = new Table(tableName, columns);

                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split(",", -1);
                    List<Object> values = new ArrayList<>();
                    for (int i = 0; i < columns.size(); i++) {
                        String raw = i < parts.length ? parts[i] : "";
                        values.add(columns.get(i).getType() == DataType.INT
                                ? Integer.parseInt(raw.isEmpty() ? "0" : raw)
                                : raw);
                    }
                    table.insert(new Row(values));
                }
                tables.put(tableName.toLowerCase(), table);
            } catch (IOException e) {
                System.out.println("  Warning: could not load " + f.getName());
            }
        }
    }
}