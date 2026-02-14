package org.softmotion.service;

import lombok.extern.slf4j.Slf4j;
import org.softmotion.xml.parser.XmlParserService;

import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class DbService {

    private final String dbUrl;
    private final String user;
    private final String password;
    private final XmlParserService xmlParser;

    public DbService(String dbUrl, String user, String password, XmlParserService xmlParser) {
        this.dbUrl = dbUrl;
        this.user = user;
        this.password = password;
        this.xmlParser = xmlParser;
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(dbUrl, user, password);
    }

    public void executeRawSql(String sql) {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            log.info("SQL выполнен успешно: {}", sql);
        } catch (SQLException e) {
            log.error("Ошибка выполнения SQL: {}", sql, e);
        }
    }

    public List<String> getColumnNames(String tableName) {
        List<String> columns = new ArrayList<>();
        try (Connection conn = getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            try (ResultSet rs = metaData.getColumns(null, null, tableName.toLowerCase(), null)) {
                while (rs.next()) {
                    columns.add(rs.getString("COLUMN_NAME"));
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка при получении колонок для {}: {}", tableName, e.getMessage());
        }
        return columns;
    }

    public boolean isColumnId(String tableName, String columnName) {
        try (Connection conn = getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();

            try (ResultSet rs = metaData.getPrimaryKeys(null, null, tableName.toLowerCase())) {
                while (rs.next()) {
                    if (columnName.equalsIgnoreCase(rs.getString("COLUMN_NAME"))) return true;
                }
            }

            try (ResultSet rs = metaData.getIndexInfo(null, null, tableName.toLowerCase(), true, false)) {
                while (rs.next()) {
                    if (columnName.equalsIgnoreCase(rs.getString("COLUMN_NAME"))) return true;
                }
            }
        } catch (SQLException e) {
            log.error("Ошибка проверки уникальности: {}", e.getMessage());
        }
        return false;
    }

    public String getDDLChange(String tableName, Map<String, String> xmlSampleRow) {
        List<String> dbColumns = getColumnNames(tableName);
        if (dbColumns.isEmpty()) return "";

        StringBuilder alterSql = new StringBuilder();
        for (String xmlColumn : xmlSampleRow.keySet()) {
            if (dbColumns.stream().noneMatch(c -> c.equalsIgnoreCase(xmlColumn))) {
                if (!alterSql.isEmpty()) alterSql.append("\n");
                alterSql.append(String.format("ALTER TABLE %s ADD COLUMN %s TEXT;", tableName, xmlColumn));
            }
        }
        return alterSql.toString();
    }

    public String getTableDDL(String tableName) {
        List<String> columns = xmlParser.getColumnNames(tableName);
        if (columns.isEmpty()) {
            throw new RuntimeException("В XML не найдено колонок для таблицы: " + tableName);
        }

        StringBuilder ddl = new StringBuilder("CREATE TABLE IF NOT EXISTS " + tableName + " (\n");
        ddl.append("    id TEXT PRIMARY KEY,\n");
        for (String col : columns) {
            if (col.equalsIgnoreCase("id")) continue;
            ddl.append("    ").append(col).append(" TEXT,\n");
        }
        ddl.setLength(ddl.length() - 2);
        ddl.append("\n);");
        return ddl.toString();
    }

    public void update() {
        xmlParser.getTableNames().forEach(this::update);
    }

    public void update(String tableName) {
        List<String> xmlColumns = xmlParser.getColumnNames(tableName);
        List<Map<String, String>> tableData = xmlParser.getTableData(tableName);

        if (tableData.isEmpty()) {
            log.warn("Нет данных для обновления таблицы {}", tableName);
            return;
        }

        try (Connection conn = getConnection()) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(getTableDDL(tableName));
            }

            String alterSql = getDDLChange(tableName, tableData.getFirst());
            if (!alterSql.isBlank()) {
                log.info("Обнаружены новые колонки. Выполняю миграцию...");
                executeRawSql(alterSql);
                xmlColumns = xmlParser.getColumnNames(tableName);
            }

            conn.setAutoCommit(false);
            try {
                executeBatchUpsert(conn, tableName, xmlColumns, tableData);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка БД при обновлении " + tableName, e);
        }
    }

    private void executeBatchUpsert(Connection conn, String tableName, List<String> columns, List<Map<String, String>> data) throws SQLException {
        String columnNames = String.join(", ", columns);
        String placeholders = columns.stream().map(c -> "?").collect(Collectors.joining(", "));
        String updateSet = columns.stream()
                .filter(c -> !c.equalsIgnoreCase("id"))
                .map(c -> c + " = EXCLUDED." + c)
                .collect(Collectors.joining(", "));

        String sql = String.format(
                "INSERT INTO %s (%s) VALUES (%s) ON CONFLICT (id) DO UPDATE SET %s",
                tableName, columnNames, placeholders, updateSet
        );

        Set<String> seenVendorCodes = new HashSet<>();

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (Map<String, String> row : data) {
                String vCode = row.get("vendorCode");
                if (vCode != null && !vCode.isBlank()) {
                    if (seenVendorCodes.contains(vCode)) {
                        log.warn("Дубликат vendorCode '{}' для ID: {}", vCode, row.get("id"));
                    } else {
                        seenVendorCodes.add(vCode);
                    }
                }

                for (int i = 0; i < columns.size(); i++) {
                    pstmt.setString(i + 1, row.getOrDefault(columns.get(i), null));
                }
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }
}