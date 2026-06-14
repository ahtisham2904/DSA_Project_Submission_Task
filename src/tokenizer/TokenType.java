package tokenizer;

public enum TokenType {
    // Keywords
    CREATE, TABLE, INSERT, INTO, VALUES,
    SELECT, FROM, WHERE, UPDATE, SET,
    DELETE, DROP, SHOW, TABLES,

    // Data types
    INT, TEXT,

    // Symbols
    LPAREN,      // (
    RPAREN,      // )
    COMMA,       // ,
    STAR,        // *
    EQUALS,      // =

    // Comparison operators
    NOT_EQUALS,  // !=
    LESS,        //
    GREATER,     // >
    LESS_EQ,     // <=
    GREATER_EQ,  // >=

    // Logical
    AND, OR,

    // add inside the enum, after OR
    ORDER, BY, LIMIT, ASC, DESC,
    COUNT, SUM, AVG, MIN, MAX,
    JOIN, ON, INNER,
    BEGIN, COMMIT, ROLLBACK,
    GROUP,   // add after ROLLBACK
    DATABASE, USE,
    HAVING,
    COLUMNS,
    ALTER, ADD, COLUMN,
    PRIMARY, KEY, FOREIGN, REFERENCES, UNIQUE, NOT, NULL_TYPE,

    // Values
    IDENTIFIER,  // table names, column names
    INT_LITERAL, // 42
    TEXT_LITERAL,// Ali, "hello"

    EOF          // end of input
}