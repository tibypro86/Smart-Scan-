package in.insightforge;

import java.sql.*;
import java.util.*;

public final class Database {
    private static final String URL = "jdbc:sqlite:insightforge.db";
    private Database() {}

    public static void init() throws SQLException {
        try (Connection c = DriverManager.getConnection(URL); Statement s = c.createStatement()) {
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS school_enrolment (
                  school_id TEXT, school_name TEXT, district TEXT, year INTEGER,
                  enrolled INTEGER, attendance_pct REAL
                )
                """);
            try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM school_enrolment")) {
                if (rs.next() && rs.getInt(1) > 0) return;
            }
            String[][] data = {
              {"S01","Riverdale School","North", "2022","420","91.2"},
              {"S01","Riverdale School","North", "2023","398","89.1"},
              {"S01","Riverdale School","North", "2024","371","87.5"},
              {"S02","Hill View","South", "2022","310","90.0"},
              {"S02","Hill View","South", "2023","322","91.4"},
              {"S02","Hill View","South", "2024","330","92.0"},
              {"S03","Green Valley","East", "2022","280","88.0"},
              {"S03","Green Valley","East", "2023","", "86.5"},
              {"S03","Green Valley","East", "2024","265","85.0"},
              {"S04","Sunrise Public School","West", "2022","510","94.0"},
              {"S04","Sunrise Public School","West", "2023","500","93.2"},
              {"S04","Sunrise Public School","West", "2024","480","92.1"},
              {"S05","Oakwood","North", "2022","190",""},
              {"S05","Oakwood","North", "2023","205","88.2"},
              {"S05","Oakwood","North", "2024","220","89.0"},
              {"S06","Lake School","East", "2024","150","84.0"},
              {"S06","Lake School","East", "2024","150","84.0"}
            };
            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO school_enrolment VALUES(?,?,?,?,?,?)")) {
                for (String[] row : data) {
                    p.setString(1, row[0]); p.setString(2, row[1]); p.setString(3, row[2]);
                    p.setInt(4, Integer.parseInt(row[3]));
                    if (row[4].isBlank()) p.setNull(5, Types.INTEGER); else p.setInt(5, Integer.parseInt(row[4]));
                    if (row[5].isBlank()) p.setNull(6, Types.REAL); else p.setDouble(6, Double.parseDouble(row[5]));
                    p.addBatch();
                }
                p.executeBatch();
            }
        }
    }

    public static String schema() {
        return "Table school_enrolment(school_id TEXT, school_name TEXT, district TEXT, year INTEGER, enrolled INTEGER nullable, attendance_pct REAL nullable). Contains intentionally missing values and a duplicate row.";
    }

    public static List<Map<String, Object>> queryReadOnly(String sql) throws SQLException {
        String normalized = sql.trim().toLowerCase(Locale.ROOT);
        if (!(normalized.startsWith("select ") || normalized.startsWith("with ")))
            throw new IllegalArgumentException("Only SELECT queries are allowed.");
        if (normalized.contains(";") || normalized.contains("--") || normalized.contains("/*")
                || normalized.contains("insert ") || normalized.contains("update ")
                || normalized.contains("delete ") || normalized.contains("drop ")
                || normalized.contains("alter ") || normalized.contains("attach ")
                || normalized.contains("pragma "))
            throw new IllegalArgumentException("Multiple statements or write/admin SQL are blocked.");
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(URL);
             Statement s = c.createStatement()) {
            s.setQueryTimeout(5);
            s.setMaxRows(200);
            try (ResultSet rs = s.executeQuery(sql)) {
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= n; i++) row.put(md.getColumnLabel(i), rs.getObject(i));
                    out.add(row);
                }
            }
        }
        return out;
    }
}
