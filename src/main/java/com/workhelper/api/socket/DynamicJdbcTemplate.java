package com.workhelper.api.socket;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.vo.SocketDBIfVo;
import lombok.extern.slf4j.Slf4j;

import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
//  ┌───────┬──────────────────────────────────────────────────────────────────────────────┐
//  │  값   │                                     동작                                     │
//  ├───────┼──────────────────────────────────────────────────────────────────────────────┤
//  │ KEEP  │ pkgId 기준으로 Connection을 connectionPool(ConcurrentHashMap)에 캐싱, 재사용 │
//  ├───────┼──────────────────────────────────────────────────────────────────────────────┤
//  │ EVENT │ 메서드 호출마다 새 Connection 생성 → 실행 후 즉시 close()                    │
//  └───────┴──────────────────────────────────────────────────────────────────────────────┘
//
//  지원 DB 타입 (dbType)
//
//  ORACLE, TIBERO, SQLITE, MYSQL, MARIADB, POSTGRESQL
//
//  메서드
//
//  // SELECT: 결과를 List<Map<String, Object>> 로 반환 (컬럼명 소문자)
//  List<Map<String, Object>> select(SocketDBIfVo vo, String sql, Object... params)
//
//  // INSERT / UPDATE / DELETE: 영향받은 행 수 반환
//  int insert(SocketDBIfVo vo, String sql, Object... params)
//  int update(SocketDBIfVo vo, String sql, Object... params)
//  int delete(SocketDBIfVo vo, String sql, Object... params)
//
//  // KEEP 연결 명시적 해제
//  void closeKeepConnection(String pkgId)
//
//  사용 예시
//
//  DynamicJdbcTemplate jdbc = new DynamicJdbcTemplate();
//
//  // KEEP 모드 SELECT
//  List<Map<String, Object>> rows = jdbc.select(vo, "SELECT * FROM tb_data WHERE id = ?", 1);
//
//  // EVENT 모드 INSERT
//  int affected = jdbc.insert(vo, "INSERT INTO tb_log(msg) VALUES(?)", "hello");
//
//  // KEEP 연결 해제
//  jdbc.closeKeepConnection(vo.getPkgId());

@Slf4j
public class DynamicJdbcTemplate {

    /** KEEP 모드 연결 풀 (dbAlias → Connection) */
    private static final ConcurrentHashMap<String, Connection> connectionPool = new ConcurrentHashMap<>();

    /** KEEP 모드 dbAlias 별 synchronized 모니터 객체 */
    private static final ConcurrentHashMap<String, Object> monitorMap = new ConcurrentHashMap<>();

    private static Object getMonitor(String alias) {
        return monitorMap.computeIfAbsent(alias, k -> new Object());
    }

    private static final SMap<String, String> DRIVER_MAP = new SMap<>();
    static {
        DRIVER_MAP.put("ORACLE",     "oracle.jdbc.driver.OracleDriver");
        DRIVER_MAP.put("TIBERO",     "com.tmax.tibero.jdbc.TbDriver");
        DRIVER_MAP.put("SQLITE",     "org.sqlite.JDBC");
        DRIVER_MAP.put("MYSQL",      "com.mysql.cj.jdbc.Driver");
        DRIVER_MAP.put("MARIADB",    "org.mariadb.jdbc.Driver");
        DRIVER_MAP.put("POSTGRESQL", "org.postgresql.Driver");
    }

    // -------------------------------------------------------------------------
    // 연결 관리
    // -------------------------------------------------------------------------

    private String buildJdbcUrl(SocketDBIfVo vo) {
        switch (vo.getDbType().toUpperCase()) {
            case "ORACLE":
                return "jdbc:oracle:thin:@" + vo.getHost() + ":" + vo.getPort() + ":" + vo.getSid();
            case "TIBERO":
                return "jdbc:tibero:thin:@" + vo.getHost() + ":" + vo.getPort() + ":" + vo.getSid();
            case "SQLITE":
                return "jdbc:sqlite:" + vo.getSid();
            case "MYSQL":
                return "jdbc:mysql://" + vo.getHost() + ":" + vo.getPort() + "/" + vo.getSid();
            case "MARIADB":
                return "jdbc:mariadb://" + vo.getHost() + ":" + vo.getPort() + "/" + vo.getSid();
            case "POSTGRESQL":
                return "jdbc:postgresql://" + vo.getHost() + ":" + vo.getPort() + "/" + vo.getSid();
            default:
                throw new IllegalArgumentException("unsupported Database Type: " + vo.getDbType());
        }
    }

    private Connection getConnection(SocketDBIfVo vo) throws SQLException, ClassNotFoundException {
        String dbType = vo.getDbType().toUpperCase();
        String driver = DRIVER_MAP.get(dbType);
        if (driver == null) {
            throw new IllegalArgumentException("unsupported Database Type: " + vo.getDbType());
        }
        Class.forName(driver);

        if ("KEEP".equalsIgnoreCase(vo.getKeepMode())) {
            String alias = vo.getDbAlias();
            Connection conn = connectionPool.get(alias);
            if (conn == null || conn.isClosed()) {
                conn = DriverManager.getConnection(buildJdbcUrl(vo), vo.getUsername(), vo.getPassword());
                connectionPool.put(alias, conn);
                log.info("[DynamicJdbc] KEEP 연결 생성: dbAlias={}, dbType={}", alias, dbType);
            }
            return conn;
        }

        // EVENT 모드: 매 호출마다 새 연결
        return DriverManager.getConnection(buildJdbcUrl(vo), vo.getUsername(), vo.getPassword());
    }

    private void closeIfEvent(SocketDBIfVo vo, Connection conn) {
        if (!"KEEP".equalsIgnoreCase(vo.getKeepMode()) && conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                log.warn("[DynamicJdbc] EVENT close failed: dbAlias:{}, exception:{}",vo.getDbAlias(), e.getMessage());
            }
        }
    }

    /**
     * KEEP 모드 연결을 명시적으로 해제합니다.
     */
    public void closeKeepConnection(String dbAlias) {
        synchronized (getMonitor(dbAlias)) {
            Connection conn = connectionPool.remove(dbAlias);
            if (conn != null) {
                try {
                    conn.close();
                    log.info("[DynamicJdbc] KEEP connection close: dbAlias={}", dbAlias);
                } catch (SQLException e) {
                    log.warn("[DynamicJdbc] KEEP connection close failed: dbAlias={}, error={}", dbAlias, e.getMessage());
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // SQL 실행
    // -------------------------------------------------------------------------

    /**
     * SELECT 쿼리를 실행하고 결과를 List<Map> 으로 반환합니다.
     */
    public List<SMap<String, Object>> select(SocketDBIfVo vo, String sql, Object... params) {
        if ("KEEP".equalsIgnoreCase(vo.getKeepMode())) {
            synchronized (getMonitor(vo.getDbAlias())) {
                return doSelect(vo, sql, params);
            }
        }
        return doSelect(vo, sql, params);
    }

    private List<SMap<String, Object>> doSelect(SocketDBIfVo vo, String sql, Object... params) {
        Connection conn = null;
        List<SMap<String, Object>> result = new ArrayList<>();
        try {
            conn = getConnection(vo);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindParams(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int colCount = meta.getColumnCount();
                    while (rs.next()) {
                        SMap<String, Object> row = new SMap<>();
                        for (int i = 1; i <= colCount; i++) {
                            row.put(meta.getColumnLabel(i).toUpperCase(), rs.getObject(i));
                        }
                        result.add(row);
                    }
                }
            }
        } catch (Exception e) {
            log.error("[DynamicJdbc] SELECT 실패 - sql={}, error={}", sql, e.getMessage(), e);
            throw new RuntimeException("SELECT 실패: " + e.getMessage(), e);
        } finally {
            closeIfEvent(vo, conn);
        }
        return result;
    }

    /**
     * INSERT 쿼리를 실행하고 영향받은 행 수를 반환합니다.
     */
    public int insert(SocketDBIfVo vo, String sql, Object... params) {
        return executeUpdate(vo, sql, params);
    }

    /**
     * UPDATE 쿼리를 실행하고 영향받은 행 수를 반환합니다.
     */
    public int update(SocketDBIfVo vo, String sql, Object... params) {
        return executeUpdate(vo, sql, params);
    }

    /**
     * DELETE 쿼리를 실행하고 영향받은 행 수를 반환합니다.
     */
    public int delete(SocketDBIfVo vo, String sql, Object... params) {
        return executeUpdate(vo, sql, params);
    }

    private int executeUpdate(SocketDBIfVo vo, String sql, Object... params) {
        if ("KEEP".equalsIgnoreCase(vo.getKeepMode())) {
            synchronized (getMonitor(vo.getDbAlias())) {
                return doUpdate(vo, sql, params);
            }
        }
        return doUpdate(vo, sql, params);
    }

    private int doUpdate(SocketDBIfVo vo, String sql, Object... params) {
        Connection conn = null;
        try {
            conn = getConnection(vo);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindParams(ps, params);
                return ps.executeUpdate();
            }
        } catch (Exception e) {
            log.error("[DynamicJdbc] DML 실패 - sql={}, error={}", sql, e.getMessage(), e);
            throw new RuntimeException("DML 실패: " + e.getMessage(), e);
        } finally {
            closeIfEvent(vo, conn);
        }
    }

    private void bindParams(PreparedStatement ps, Object... params) throws SQLException {
        if (params != null) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
        }
    }
}
