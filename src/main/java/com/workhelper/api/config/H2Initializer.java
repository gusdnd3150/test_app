//package com.workhelper.api.config;
//
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.core.io.ClassPathResource;
//
//import javax.sql.DataSource;
//import java.io.File;
//import java.sql.Connection;
//import java.sql.DatabaseMetaData;
//import java.sql.DriverManager;
//import java.sql.PreparedStatement;
//import java.sql.ResultSet;
//import java.sql.SQLException;
//import java.sql.Statement;
//import java.sql.Types;
//import java.util.ArrayList;
//import java.util.Collections;
//import java.util.LinkedHashMap;
//import java.util.List;
//import java.util.Map;
//
///**
// * H2 로컬 DB 초기화.
// * <ul>
// *   <li>매 기동 시 database/h2/schema.sql 실행 (CREATE TABLE IF NOT EXISTS 이므로 기존 데이터 유지)</li>
// *   <li>DB 파일이 새로 만들어진 경우에만, 지정된 SQLite 파일(core.db)의 데이터를 1회 복사</li>
// * </ul>
// */
//public final class H2Initializer {
//
//    private static final Logger logger = LoggerFactory.getLogger(H2Initializer.class);
//    private static final String SCHEMA = "database/h2/schema.sql";
//    /** 스키마 존재 여부 판단 기준 테이블 */
//    private static final String MARKER_TABLE = "TB_SK_MSG_BODY";
//
//    private H2Initializer() {
//    }
//
//    public static synchronized void init(DataSource dataSource, String sqliteImportPath) {
//        try {
//            boolean fresh = !tableExists(dataSource, MARKER_TABLE);
//
//            new ResourceDatabasePopulator(new ClassPathResource(SCHEMA)).execute(dataSource);
//            logger.info("[H2] schema applied ({})", SCHEMA);
//
//            if (fresh && sqliteImportPath != null && !sqliteImportPath.trim().isEmpty()) {
//                File sqliteFile = new File(sqliteImportPath.trim());
//                if (sqliteFile.isFile()) {
//                    importFromSqlite(dataSource, sqliteFile);
//                } else {
//                    logger.warn("[H2] SQLite import skipped, file not found: {}", sqliteFile.getAbsolutePath());
//                }
//            }
//        } catch (SQLException e) {
//            throw new IllegalStateException("H2 initialization failed", e);
//        }
//    }
//
//    private static boolean tableExists(DataSource dataSource, String table) throws SQLException {
//        try (Connection con = dataSource.getConnection();
//             PreparedStatement ps = con.prepareStatement(
//                     "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = ?")) {
//            ps.setString(1, table);
//            try (ResultSet rs = ps.executeQuery()) {
//                return rs.next() && rs.getInt(1) > 0;
//            }
//        }
//    }
//
//    /** SQLite 의 동일 이름 테이블/컬럼 데이터를 H2 로 복사 (최초 1회) */
//    private static void importFromSqlite(DataSource dataSource, File sqliteFile) throws SQLException {
//        logger.info("[H2] importing data from SQLite: {}", sqliteFile.getAbsolutePath());
//        try (Connection src = DriverManager.getConnection("jdbc:sqlite:" + sqliteFile.getPath());
//             Connection dst = dataSource.getConnection()) {
//            boolean autoCommit = dst.getAutoCommit();
//            dst.setAutoCommit(false);
//            try {
//                for (String table : h2Tables(dst)) {
//                    List<String> sqliteCols = sqliteColumns(src, table);
//                    if (sqliteCols.isEmpty()) {
//                        continue;
//                    }
//                    Map<String, Integer> targetCols = h2Columns(dst, table);
//                    List<String> cols = new ArrayList<>();
//                    for (String c : sqliteCols) {
//                        if (targetCols.containsKey(c.toUpperCase())) {
//                            cols.add(c.toUpperCase());
//                        }
//                    }
//                    if (cols.isEmpty()) {
//                        continue;
//                    }
//                    int rows = copyTable(src, dst, table, cols, targetCols);
//                    logger.info("[H2] imported {} rows into {}", rows, table);
//                }
//                dst.commit();
//            } catch (SQLException | RuntimeException e) {
//                dst.rollback();
//                throw e;
//            } finally {
//                dst.setAutoCommit(autoCommit);
//            }
//        }
//    }
//
//    private static int copyTable(Connection src, Connection dst, String table, List<String> cols,
//                                 Map<String, Integer> targetCols) throws SQLException {
//        String colList = String.join(",", cols);
//        String marks = String.join(",", Collections.nCopies(cols.size(), "?"));
//        int rows = 0;
//        try (Statement st = src.createStatement();
//             ResultSet rs = st.executeQuery("SELECT " + colList + " FROM " + table);
//             PreparedStatement ps = dst.prepareStatement("INSERT INTO " + table + " (" + colList + ") VALUES (" + marks + ")")) {
//            while (rs.next()) {
//                for (int i = 0; i < cols.size(); i++) {
//                    Object v = rs.getObject(i + 1);
//                    // SQLite 는 숫자 컬럼에 '' 가 들어갈 수 있음 -> NULL 로 변환
//                    if (v instanceof String && ((String) v).trim().isEmpty() && isNumeric(targetCols.get(cols.get(i)))) {
//                        v = null;
//                    }
//                    ps.setObject(i + 1, v);
//                }
//                ps.addBatch();
//                rows++;
//            }
//            if (rows > 0) {
//                ps.executeBatch();
//            }
//        }
//        return rows;
//    }
//
//    private static boolean isNumeric(Integer sqlType) {
//        if (sqlType == null) {
//            return false;
//        }
//        switch (sqlType) {
//            case Types.INTEGER:
//            case Types.BIGINT:
//            case Types.SMALLINT:
//            case Types.TINYINT:
//            case Types.NUMERIC:
//            case Types.DECIMAL:
//            case Types.DOUBLE:
//            case Types.FLOAT:
//            case Types.REAL:
//                return true;
//            default:
//                return false;
//        }
//    }
//
//    private static List<String> h2Tables(Connection dst) throws SQLException {
//        List<String> tables = new ArrayList<>();
//        try (ResultSet rs = dst.getMetaData().getTables(null, "PUBLIC", "%", new String[]{"TABLE", "BASE TABLE"})) {
//            while (rs.next()) {
//                tables.add(rs.getString("TABLE_NAME"));
//            }
//        }
//        return tables;
//    }
//
//    private static Map<String, Integer> h2Columns(Connection dst, String table) throws SQLException {
//        Map<String, Integer> cols = new LinkedHashMap<>();
//        DatabaseMetaData md = dst.getMetaData();
//        try (ResultSet rs = md.getColumns(null, "PUBLIC", table, "%")) {
//            while (rs.next()) {
//                cols.put(rs.getString("COLUMN_NAME"), rs.getInt("DATA_TYPE"));
//            }
//        }
//        return cols;
//    }
//
//    private static List<String> sqliteColumns(Connection src, String table) throws SQLException {
//        List<String> cols = new ArrayList<>();
//        try (PreparedStatement ps = src.prepareStatement("SELECT name FROM pragma_table_info(?)")) {
//            ps.setString(1, table);
//            try (ResultSet rs = ps.executeQuery()) {
//                while (rs.next()) {
//                    cols.add(rs.getString(1));
//                }
//            }
//        }
//        return cols;
//    }
//}
