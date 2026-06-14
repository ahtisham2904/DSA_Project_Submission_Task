<div align="center">

# ⚡ MiniSQL Engine v2.0

### A fully functional relational database engine with professional JavaFX GUI — built from scratch in pure Java

![Java](https://img.shields.io/badge/Java-26-orange?style=for-the-badge&logo=openjdk)
![JavaFX](https://img.shields.io/badge/JavaFX-26-blue?style=for-the-badge)
![JUnit](https://img.shields.io/badge/JUnit-5-green?style=for-the-badge&logo=junit5)
![License](https://img.shields.io/badge/License-Academic-purple?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-Complete-brightgreen?style=for-the-badge)
![Libraries](https://img.shields.io/badge/External_Libraries-Zero-red?style=for-the-badge)

> No JDBC. No Hibernate. No external database. No frameworks.
> Just pure Java — hand-written from a blank file.

**M. Ahtisham Tanveer** · L1F24BSSE0066 · Section D7 · Semester 4 · DSA Lab

---

[Features](#-features) · [Quick Start](#-quick-start) · [GUI Guide](#-gui-guide) · [SQL Reference](#-sql-reference) · [Architecture](#-architecture) · [Data Structures](#-data-structures) · [Testing](#-testing)

</div>

---

## 🧠 What Is This?

Most student projects **use** a database. This project **is** a database.

MiniSQL Engine v2.0 is a console + GUI relational database engine that:

- Parses SQL text through a **hand-written tokenizer and parser**
- Executes queries using **custom DSA implementations** (HashMap, TreeMap, Stack, Queue, LinkedHashMap)
- Persists data to **CSV files on disk** with full constraint metadata
- Provides a **professional JavaFX GUI** with dark/light themes, forms, and live previews
- Enforces **column constraints** — PRIMARY KEY, NOT NULL, UNIQUE, FOREIGN KEY
- Supports **transactions** with full undo log (BEGIN / COMMIT / ROLLBACK)

```
SQL input  →  Tokenizer  →  Parser  →  CommandQueue  →  Executor  →  StorageEngine  →  CSV files
                                                              ↓
                                                         JavaFX GUI
```

---

## ✨ Features

| Category | What Is Supported |
|---|---|
| **CRUD** | `SELECT` `INSERT` `UPDATE` `DELETE` |
| **WHERE** | All 6 operators `=` `!=` `<` `>` `<=` `>=` |
| **Compound WHERE** | `AND` / `OR` chaining — multiple conditions |
| **Sorting** | `ORDER BY col ASC \| DESC` |
| **Pagination** | `LIMIT n` |
| **Aggregates** | `COUNT(*)` `SUM()` `AVG()` `MIN()` `MAX()` |
| **Grouping** | `GROUP BY` — one row per distinct value |
| **Group Filtering** | `HAVING` — filter groups after GROUP BY |
| **Joins** | `INNER JOIN ... ON t1.col = t2.col` |
| **Transactions** | `BEGIN` `COMMIT` `ROLLBACK` — full undo log |
| **Constraints** | `PRIMARY KEY` `NOT NULL` `UNIQUE` `FOREIGN KEY REFERENCES` |
| **Schema Modification** | `ALTER TABLE ADD COLUMN` / `DROP COLUMN` |
| **Multiple Databases** | `CREATE DATABASE` `USE` `DROP DATABASE` `SHOW DATABASES` |
| **Schema** | `CREATE TABLE` `DROP TABLE` `SHOW TABLES` `SHOW COLUMNS FROM` |
| **Persistence** | Auto-save CSV with constraint metadata, reload on startup |
| **Batch Mode** | Multiple statements separated by `;` |
| **JavaFX GUI** | Professional dark/light theme — Insert, Update, Delete, Alter via forms |
| **Query Explain** | Step-by-step execution plan with timing |
| **Error Hints** | Typo detection via Levenshtein distance (DSA bonus) |
| **History** | Full query history — copy, delete, one-click reload |

---

## 🚀 Quick Start

### Requirements

- Java 26 (OpenJDK)
- JavaFX 26 SDK — download from [gluonhq.com/products/javafx](https://gluonhq.com/products/javafx/)
- IntelliJ IDEA (recommended)
- JUnit 5 — `junit-platform-console-standalone-1.10.2.jar`

### Setup in IntelliJ

**1. Open the project**
```
File → Open → select the MiniSQL/ folder
```

**2. Add JavaFX library**
```
File → Project Structure → Libraries → + → Java
→ Navigate to: D:\Softwares\javafx-sdk-26\lib
→ Select all JARs → OK → Apply
```

**3. Add VM options**
```
Run → Edit Configurations → Modify options → Add VM options
```
Paste:
```
--module-path "D:\Softwares\javafx-sdk-26\lib" --add-modules javafx.controls,javafx.fxml --enable-native-access=javafx.graphics
```

**4. Run**
```
Right-click src/main/Main.java → Run 'Main.main()'
```

---

## 🖥️ GUI Guide

### Layout Overview

```
┌─────────────────────────────────────────────────────────────────┐
│  ⚡ MiniSQL Engine v2.0              [university]   [☀ Light]   │  ← Title bar
├──────────────┬──────────────────────────────────────────────────┤
│              │  [▶ Run] [Explain] [Format] [Clear] [History]    │  ← Toolbar
│  DATABASES   ├──────────────────────────────────────────────────┤
│  ▼university │  1  SELECT * FROM students;                      │  ← SQL Editor
│    ⊞students │  2                                               │
│    ⊞courses  ├──────────────────────────────────────────────────┤
│              │  Results │ Insert │ Update │ Delete │ Alter │ .. │  ← Tabs
│  QUICK       ├──────────────────────────────────────────────────┤
│  + Insert    │                                                   │
│  ✎ Update    │           Results / Form panel                   │
│  ◫ Alter     │                                                   │
│  ⊞ New table │                                                   │
│  ✕ Delete    ├──────────────────────────────────────────────────┤
│              │  ✓ 6 rows returned    university         0.4ms   │  ← Status bar
└──────────────┴──────────────────────────────────────────────────┘
```

### Sidebar — Databases and Tables

- **Database dropdown** — switch between databases instantly
- **Click a table name** → `SELECT * FROM table` runs immediately
- **Right-click a table** → context menu:
  - Select all rows
  - Insert row
  - Update rows
  - Alter table
  - Show columns
  - Drop table *(with confirmation)*
- **Quick action buttons** — open the correct form with that table pre-selected

### Tabs

| Tab | What it does |
|---|---|
| **Results** | Shows query output as a colored table — numbers in yellow |
| **Insert row** | Form with constraint badges — PK required, others optional |
| **Update** | WHERE + SET dropdowns with live SQL preview |
| **Delete** | Row preview with checkboxes — select rows then delete |
| **Alter table** | Add column (with PK/NN/UQ/FK) or Drop column |
| **Create table** | Scrollable column builder with constraint checkboxes |
| **Explain** | Step-by-step query plan with index hit/miss badges |
| **History** | All past queries — copy, delete, click to reload |

### Theme Toggle

Click **☀ Light** / **☾ Dark** in the top right to switch themes instantly.

### Keyboard Shortcuts

| Shortcut | Action |
|---|---|
| `Ctrl + Enter` | Run the query in the editor |
| `Tab` | Insert 4 spaces in the editor |

---

## 📖 SQL Reference

### 🗄️ Databases

```sql
CREATE DATABASE university
USE university
DROP DATABASE university
SHOW DATABASES
```

### 📋 Tables with Constraints

```sql
-- Full constraint syntax
CREATE TABLE students (
  id   INT  PRIMARY KEY,
  name TEXT NOT NULL,
  email TEXT UNIQUE,
  age  INT
)

-- Foreign key
CREATE TABLE enrollments (
  sid    INT REFERENCES students,
  course TEXT NOT NULL,
  grade  INT
)

DROP TABLE students
SHOW TABLES
SHOW COLUMNS FROM students
```

### ➕ INSERT — constraint enforced

```sql
INSERT INTO students VALUES (1, Ahmed, ahmed@mail.com, 20)

-- Errors caught automatically:
-- Empty PK    → Error: PRIMARY KEY column 'id' cannot be empty
-- Duplicate PK → Error: Duplicate PRIMARY KEY value '1'
-- Empty NN    → Error: Column 'name' has NOT NULL constraint
-- FK violation → Error: Foreign key violation: '99' does not exist
```

### 🔍 SELECT — All forms

```sql
-- Basic
SELECT * FROM students
SELECT name, age FROM students

-- WHERE single condition
SELECT * FROM students WHERE age > 18
SELECT * FROM students WHERE id = 1

-- WHERE compound AND / OR
SELECT * FROM students WHERE age > 18 AND name = Ahmed
SELECT * FROM students WHERE age < 18 OR age > 25
SELECT * FROM students WHERE age > 18 AND age < 25 AND id > 2

-- ORDER BY + LIMIT
SELECT * FROM students ORDER BY age DESC
SELECT * FROM students ORDER BY name ASC LIMIT 5

-- Aggregates
SELECT COUNT(*) FROM students
SELECT COUNT(*), AVG(age), MIN(age), MAX(age) FROM students
SELECT age, COUNT(*) FROM students GROUP BY age
SELECT age, COUNT(*) FROM students GROUP BY age HAVING COUNT(*) > 1
SELECT age, COUNT(*) FROM students GROUP BY age HAVING COUNT(*) > 1 ORDER BY COUNT(*) DESC

-- INNER JOIN
SELECT * FROM students JOIN enrollments ON students.id = enrollments.sid
SELECT name, course, grade FROM students
  JOIN enrollments ON students.id = enrollments.sid
  WHERE grade > 80
  ORDER BY grade DESC
```

### ✏️ UPDATE

```sql
UPDATE students SET age = 21 WHERE id = 1
UPDATE students SET age = 25, name = Ahmed WHERE id = 1
UPDATE students SET age = 99 WHERE age < 18 OR id = 5
```

### 🗑️ DELETE

```sql
DELETE FROM students WHERE id = 1
DELETE FROM students WHERE age < 18 OR age > 25
```

### 🔧 ALTER TABLE

```sql
-- Add columns with constraints
ALTER TABLE students ADD COLUMN grade INT
ALTER TABLE students ADD COLUMN email TEXT NOT NULL
ALTER TABLE students ADD COLUMN code INT UNIQUE

-- Drop columns
ALTER TABLE students DROP COLUMN grade
```

### 🔄 Transactions

```sql
-- COMMIT — save all changes permanently
BEGIN
INSERT INTO students VALUES (5, Zara, zara@mail.com, 25)
UPDATE students SET age = 30 WHERE id = 1
DELETE FROM students WHERE id = 3
COMMIT

-- ROLLBACK — undo everything since BEGIN
BEGIN
DELETE FROM students WHERE id = 2
INSERT INTO students VALUES (9, Ghost, ghost@mail.com, 99)
UPDATE students SET age = 999 WHERE id = 1
ROLLBACK
-- All three changes reversed — data back to original
```

### ⚡ Batch Mode

```sql
-- Semicolons separate multiple statements
INSERT INTO students VALUES (1, Ahmed, a@mail.com, 20); INSERT INTO students VALUES (2, Sara, s@mail.com, 22); SELECT * FROM students
```

### 🛠️ Utility Commands

```sql
HELP      -- show all supported commands
HISTORY   -- show last 50 commands (console mode)
EXIT      -- save all data and quit
```

---

## 🏗️ Architecture

### Project Structure

```
MiniSQL/
├── src/
│   ├── main/
│   │   ├── Main.java                    # entry point
│   │   └── Shell.java                   # console REPL + batch mode
│   │
│   ├── domain/                          # pure data classes
│   │   ├── Column.java                  # name + type + PK/NN/UQ/FK flags
│   │   ├── DataType.java                # INT | TEXT
│   │   ├── Row.java                     # list of cell values
│   │   └── QueryResult.java             # what executor returns
│   │
│   ├── tokenizer/                       # layer 1 — lexical analysis
│   │   ├── TokenType.java               # 60+ token types
│   │   ├── Token.java                   # type + value
│   │   └── Tokenizer.java               # character-by-character scanner
│   │
│   ├── parser/                          # layer 2 — syntax analysis
│   │   ├── Command.java                 # abstract base + Type enum
│   │   ├── WhereClause.java             # compound AND/OR conditions
│   │   ├── AggregateFunction.java       # COUNT/SUM/AVG/MIN/MAX
│   │   ├── SelectCommand.java           # GROUP BY, HAVING, ORDER BY, LIMIT
│   │   ├── InsertCommand.java
│   │   ├── UpdateCommand.java
│   │   ├── DeleteCommand.java
│   │   ├── CreateTableCommand.java
│   │   ├── AlterTableAddCommand.java
│   │   ├── AlterTableDropColumnCommand.java
│   │   ├── DropTableCommand.java
│   │   ├── ShowTablesCommand.java
│   │   ├── ShowColumnsCommand.java
│   │   ├── JoinCommand.java
│   │   ├── BeginCommand.java
│   │   ├── CommitCommand.java
│   │   ├── RollbackCommand.java
│   │   ├── CreateDatabaseCommand.java
│   │   ├── UseDatabaseCommand.java
│   │   ├── DropDatabaseCommand.java
│   │   ├── ShowDatabasesCommand.java
│   │   └── Parser.java
│   │
│   ├── executor/                        # layer 3 — execution
│   │   ├── Executor.java                # routes + runs all commands
│   │   ├── CommandQueue.java            # FIFO write-ahead log buffer
│   │   ├── TransactionManager.java      # undo log for ROLLBACK
│   │   ├── ErrorHandler.java            # Levenshtein + friendly messages
│   │   └── ValidationException.java     # user-error exception type
│   │
│   ├── storage/                         # layer 4 — memory + disk
│   │   ├── Table.java                   # ArrayList<Row> + indexes + constraints
│   │   ├── Index.java                   # HashMap — O(1) PK lookup
│   │   ├── RangeIndex.java              # TreeMap — O(log n) range queries
│   │   └── StorageEngine.java           # multi-db manager + CSV I/O
│   │
│   └── gui/                             # layer 5 — JavaFX GUI
│       ├── MiniSQLApp.java              # JavaFX Application entry point
│       ├── MainController.java          # wires all panels together
│       ├── ThemeManager.java            # dark/light CSS — 200+ rules
│       ├── SidebarPanel.java            # database tree + context menu
│       ├── EditorPanel.java             # SQL editor with line numbers
│       ├── ResultPanel.java             # colored TableView results
│       ├── ExplainPanel.java            # query execution plan
│       ├── InsertFormPanel.java         # form with constraint badges
│       ├── UpdateFormPanel.java         # WHERE + SET with live preview
│       ├── DeleteFormPanel.java         # row preview with checkboxes
│       ├── AlterTablePanel.java         # add/drop column with preview
│       ├── CreateTablePanel.java        # scrollable column builder
│       └── HistoryPanel.java            # query history with copy/delete
│
├── test/                                # 50 JUnit 5 tests
│   ├── TokenizerTest.java               # 8 tests
│   ├── ParserTest.java                  # 12 tests
│   ├── StorageTest.java                 # 9 tests
│   ├── ExecutorTest.java                # 13 tests
│   └── TransactionTest.java             # 8 tests
│
├── data/                                # auto-created on first run
│   └── [database]/
│       └── [table].csv                  # schema + constraints + rows
│
└── README.md
```

### Request Lifecycle

```
User action (form click or SQL typed)
        │
        ▼
  MainController / Shell
        │  splits on ; for batch mode
        ▼
  Tokenizer ──────── character scanner → List<Token>
        │
        ▼
  Parser ─────────── token consumer → Command object
        │             WhereClause holds AND/OR chain
        │             SelectCommand holds GROUP BY, HAVING, ORDER BY
        ▼
  CommandQueue ────── enqueue (write-ahead log)
        │
        ▼
  Executor ──────────  switch on Command.Type
        │               validateConstraints() before every INSERT
        │               evaluateWhere() for AND/OR chains
        │               executeGroupBy() with LinkedHashMap
        │               executeJoin() nested-loop O(n×m)
        │               TransactionManager logs every write
        ▼
  StorageEngine ────── Table(ArrayList) + Index(HashMap) + RangeIndex(TreeMap)
        │
        ▼
  data/[database]/[table].csv
        │
        ▼
  ResultPanel (GUI) / Shell printer (console)
```

---

## 🧩 Data Structures

Every structure solves a real database problem — none are decorative.

| Structure | Class | Purpose | Performance |
|---|---|---|---|
| `ArrayList<Row>` | `Table.java` | Ordered row storage | O(1) append, O(n) scan |
| `HashMap<Key,Row>` | `Index.java` | Primary key O(1) lookup | O(1) average |
| `TreeMap<Key,Row>` | `RangeIndex.java` | Range queries `>` `<` `>=` `<=` | O(log n) |
| `Stack<Token>` | `Parser.java` | WHERE operator precedence | O(n) |
| `Queue<Command>` | `CommandQueue.java` | FIFO write-ahead log buffer | O(1) both ends |
| `LinkedList<String>` | `HistoryPanel.java` | Bounded query history (50) | O(1) both ends |
| `LinkedHashMap` | `Executor.java` | GROUP BY ordered bucketing | O(1) insert |
| `int[][] DP matrix` | `ErrorHandler.java` | Levenshtein typo detection | O(m×n) |
| `ArrayList<Column>` | `Table.java` | Column schema + constraints | O(1) index |
| `ObservableList` | `DeleteFormPanel.java` | JavaFX reactive checkbox table | O(1) notify |

---

## 💾 Data Storage

Each database is a folder. Each table is a CSV file with constraint metadata:

```
data/
├── university/
│   ├── students.csv
│   └── enrollments.csv
└── hospital/
    └── patients.csv
```

**students.csv — constraint format:**
```
id:INT:PK,name:TEXT:NN,email:TEXT:UQ,age:INT
1,Ahmed,ahmed@mail.com,20
2,Sara,sara@mail.com,22
3,Ali,,18
```

- First line = schema with constraint flags (`:PK` `:NN` `:UQ` `:FK=table.col`)
- Constraints survive app restarts — fully restored on `USE database`
- Tables auto-save on every write and on `EXIT`

---

## ⚠️ Error Handling

Friendly messages with hints — never raw stack traces:

```sql
sql> SELCT * FROM students
  Error: Unknown command 'SELCT'.
  Hint:  Did you mean SELECT?

sql> SELECT * FROM studens
  Error: Table 'studens' does not exist.
  Hint:  Did you mean 'students'?

sql> INSERT INTO students VALUES (1, Ahmed, a@mail.com, 20)
  Error: Duplicate PRIMARY KEY value '1' in column 'id'.
  Hint:  Choose a different value — primary keys must be unique.

sql> INSERT INTO students VALUES (, Ahmed, a@mail.com, 20)
  Error: PRIMARY KEY column 'id' cannot be empty or null.
  Hint:  Every row must have a unique non-empty primary key.

sql> INSERT INTO students VALUES (3, , a@mail.com, 18)
  Error: Column 'name' has a NOT NULL constraint — it cannot be empty.
  Hint:  Provide a value for this column.

sql> INSERT INTO enrollments VALUES (99, Math, 90)
  Error: Foreign key violation: '99' does not exist in table 'students'.
  Hint:  Insert the referenced row in 'students' first.

sql> COMMIT
  Error: No active transaction.
  Hint:  Start one with BEGIN.
```

Typo hints use **Levenshtein distance** — a dynamic programming algorithm that counts minimum character edits. Suggestions only appear when distance ≤ 3.

---

## 🧪 Testing

### Setup JUnit 5

Download:
```
https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar
```

In IntelliJ: **File → Project Structure → Modules → Dependencies → + → JARs** → select JAR → OK

### Run all tests

```
Right-click test/ folder → Run All Tests
```

### Results

```
TokenizerTest     ✓   8 / 8    keywords, operators, literals, EOF
ParserTest        ✓  12 / 12   every command type and error cases
StorageTest       ✓   9 / 9    HashMap O(1), TreeMap ranges, Queue FIFO
ExecutorTest      ✓  13 / 13   full end-to-end SQL execution
TransactionTest   ✓   8 / 8    ROLLBACK reverses INSERT DELETE UPDATE
─────────────────────────────────────────────────────────────────
Total             ✓  50 / 50   all passed ✓
```

---

## 🎯 Full Demo Session

```sql
(no db)> CREATE DATABASE university
  Database 'university' created.

(no db)> USE university
  Switched to database 'university'.

[university]> CREATE TABLE students (id INT PRIMARY KEY, name TEXT NOT NULL, age INT)
  Table 'students' created.

[university]> CREATE TABLE enrollments (sid INT REFERENCES students, course TEXT, grade INT)
  Table 'enrollments' created.

[university]> INSERT INTO students VALUES (1, Ahmed, 20); INSERT INTO students VALUES (2, Sara, 22); INSERT INTO students VALUES (3, Ali, 18)
  1 row inserted.  (×3)

[university]> INSERT INTO students VALUES (1, Duplicate, 25)
  Error: Duplicate PRIMARY KEY value '1' in column 'id'.
  Hint:  Choose a different value — primary keys must be unique.

[university]> SELECT * FROM students WHERE age > 18 AND age < 22 ORDER BY name ASC
  +----+-------+-----+
  | id | name  | age |
  +----+-------+-----+
  | 1  | Ahmed | 20  |
  +----+-------+-----+
  1 row(s)

[university]> SELECT age, COUNT(*) FROM students GROUP BY age HAVING COUNT(*) >= 1 ORDER BY age ASC
  +-----+----------+
  | age | COUNT(*) |
  +-----+----------+
  | 18  | 1        |
  | 20  | 1        |
  | 22  | 1        |
  +-----+----------+
  3 row(s)

[university]> ALTER TABLE students ADD COLUMN grade INT
  Column 'grade' added to 'students'.

[university]> UPDATE students SET grade = 95 WHERE id = 1
  1 row(s) updated.

[university]> BEGIN
  Transaction started.

[university]> DELETE FROM students WHERE id = 3
  1 row(s) deleted.

[university]> UPDATE students SET age = 999 WHERE id = 1
  1 row(s) updated.

[university]> ROLLBACK
  Transaction rolled back. All changes undone.

[university]> SELECT * FROM students
  +----+-------+-----+-------+
  | id | name  | age | grade |
  +----+-------+-----+-------+
  | 1  | Ahmed | 20  | 95    |
  | 2  | Sara  | 22  | 0     |
  | 3  | Ali   | 18  | 0     |
  +----+-------+-----+-------+
  3 row(s)

[university]> EXIT
  Data saved. Goodbye!
```

---

## 🛠️ Technologies

| Tool | Purpose |
|---|---|
| Java 26 (OpenJDK) | Core language |
| JavaFX 26 | Professional GUI framework |
| JUnit 5 | Unit testing |
| IntelliJ IDEA | IDE |
| Git + GitHub | Version control |
| Pure Java stdlib | Everything else — zero external deps |

---

<div align="center">

Built with 💻 by **M. Ahtisham Tanveer**
L1F24BSSE0066 · Section D7 · Semester 4 · DSA Lab

*No external database libraries were used in the making of this project.*

</div>
