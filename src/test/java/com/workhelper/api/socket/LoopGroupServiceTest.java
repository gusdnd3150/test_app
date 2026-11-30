//package com.workhelper.api.socket;
//
//import com.workhelper.api.socket.protocol.Protocol;
//import com.workhelper.api.socket.vo.SocketLoopVo;
//import com.workhelper.api.socket.vo.SocketVo;
//import io.netty.channel.embedded.EmbeddedChannel;
//import org.apache.ibatis.builder.xml.XMLMapperBuilder;
//import org.apache.ibatis.mapping.Environment;
//import org.apache.ibatis.session.Configuration;
//import org.apache.ibatis.session.SqlSessionFactoryBuilder;
//
//import org.junit.jupiter.api.Test;
//import org.mybatis.spring.SqlSessionTemplate;
//import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
//import org.springframework.jdbc.datasource.DataSourceTransactionManager;
//import org.springframework.jdbc.datasource.DriverManagerDataSource;
//
//import java.io.InputStream;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.sql.Connection;
//import java.sql.ResultSet;
//import java.sql.Statement;
//import java.util.LinkedHashMap;
//import java.util.Map;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//public class LoopGroupServiceTest {
//
//
//    @Test
//    public void crudAndRollback() throws Exception {
//        Path file = Files.createTempFile("loop-group-test-", ".db");
//        DriverManagerDataSource ds = new DriverManagerDataSource("jdbc:sqlite:" + file);
//        try {
//            try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
//                s.execute("CREATE TABLE TB_SK_PKG_SK_MST (PKG_ID TEXT, LOOP_GRP TEXT, END_POINT_ROLE TEXT, SOCKET_TY TEXT, CONN_TYPE TEXT, HD_ID TEXT, LOOP_THR_CNT INTEGER, USE_YN TEXT, DELIMITER TEXT, MAX_LENG INTEGER, MIN_LENG INTEGER, WK_THR_CNT INTEGER, WEBSK_PATH TEXT, LOAD_TYPE TEXT, LOG_YN TEXT, PRIMARY KEY(PKG_ID,LOOP_GRP))");
//                s.execute("CREATE TABLE TB_SK_MSG_HD (HD_ID TEXT PRIMARY KEY, HD_TYPE TEXT)");
//                s.execute("CREATE TABLE TB_SK_PKG_SK_DT (LOOP_GRP TEXT, SK_ID TEXT)");
//                s.execute("CREATE TABLE TB_SK_PKG_SK_BZ (PKG_ID TEXT, LOOP_GRP TEXT)");
//                s.execute("CREATE TABLE TB_SK_PKG_SK_IN (PKG_ID TEXT, IN_LOOP_GRP TEXT)");
//            }
//            Configuration config = new Configuration(new Environment("test", new SpringManagedTransactionFactory(), ds));
//            String resource = "database/sqllite/testapi/SocektSystem/loopGroup.xml";
//            try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
//                new XMLMapperBuilder(input, config, resource, config.getSqlFragments()).parse();
//            }
//            SqlSessionTemplate sql = new SqlSessionTemplate(new SqlSessionFactoryBuilder().build(config));
//            LoopGroupService service = new LoopGroupService(sql, null, new DataSourceTransactionManager(ds));
//            Map<String, Object> data = values();
//            service.save(data, true);
//            assertEquals(1, service.list("TEST").size());
//            assertEquals("N", service.list("TEST").get(0).get("USE_YN"));
//            assertThrows(IllegalArgumentException.class, () -> service.save(data, true));
//            data.put("MAX_LENG", 4096);
//            data.put("LOG_YN", "N");
//            service.save(data, false);
//            assertEquals(4096, ((Number) service.list("TEST").get(0).get("MAX_LENG")).intValue());
//            assertEquals("N", service.list("TEST").get(0).get("LOG_YN"));
//            Map<String, Object> missing = new LinkedHashMap<>(data);
//            missing.put("PKG_ID", "MISSING");
//            assertThrows(IllegalStateException.class, () -> service.save(missing, false));
//            try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
//                s.execute("INSERT INTO TB_SK_PKG_SK_DT VALUES ('TEST_LOOP', 'S1'), ('OTHER', 'S2')");
//                s.execute("INSERT INTO TB_SK_PKG_SK_BZ VALUES ('TEST', 'TEST_LOOP'), ('OTHER', 'OTHER')");
//                s.execute("INSERT INTO TB_SK_PKG_SK_IN VALUES ('TEST', 'TEST_LOOP'), ('OTHER', 'OTHER')");
//                s.execute("CREATE TRIGGER fail_delete BEFORE DELETE ON TB_SK_PKG_SK_MST BEGIN SELECT RAISE(ABORT, 'test rollback'); END");
//            }
//            assertThrows(RuntimeException.class, () -> service.delete("TEST", "TEST_LOOP"));
//            assertEquals(1, service.list("TEST").size());
//            assertEquals(2, count(ds, "TB_SK_PKG_SK_DT"));
//            assertEquals(2, count(ds, "TB_SK_PKG_SK_BZ"));
//            assertEquals(2, count(ds, "TB_SK_PKG_SK_IN"));
//            try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
//                s.execute("DROP TRIGGER fail_delete");
//                s.execute("INSERT INTO TB_SK_PKG_SK_MST (PKG_ID, LOOP_GRP) VALUES ('SHARED', 'TEST_LOOP')");
//            }
//            assertThrows(IllegalStateException.class, () -> service.delete("TEST", "TEST_LOOP"));
//            assertEquals(2, count(ds, "TB_SK_PKG_SK_DT"));
//            try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
//                s.execute("DELETE FROM TB_SK_PKG_SK_MST WHERE PKG_ID='SHARED'");
//            }
//            service.delete("TEST", "TEST_LOOP");
//            assertEquals(0, service.list("TEST").size());
//            assertEquals(1, count(ds, "TB_SK_PKG_SK_DT"));
//            assertEquals(1, count(ds, "TB_SK_PKG_SK_BZ"));
//            assertEquals(1, count(ds, "TB_SK_PKG_SK_IN"));
//        } finally {
//            Files.deleteIfExists(file);
//        }
//    }
//
//    @Test
//    public void runningSocketAndChannelBlockMutations() {
//        SocketLoopVo loop = new SocketLoopVo("TEST", "GUARD_TEST", "CLIENT", "UNSUPPORTED", "KEEP",
//                "", 1, "", 1024, 4, 1, "", "/", "EVENT", "Y");
//        Protocol protocol = new Protocol(loop);
//        SocketVo socket = new SocketVo("GUARD_TEST", "S1", "", "localhost", 1234, "Y", "N", "");
//        loop.addSocketVo(socket);
//        SocketMain.protocolMap.put("GUARD_TEST", protocol);
//        EmbeddedChannel channel = new EmbeddedChannel();
//        try {
//            LoopGroupService.requireStopped("GUARD_TEST");
//            socket.setIsRunning(true);
//            assertThrows(IllegalStateException.class, () -> LoopGroupService.requireStopped("GUARD_TEST"));
//            LoopGroupService service = new LoopGroupService(null, null, new DataSourceTransactionManager());
//            Map<String, Object> data = values();
//            data.put("LOOP_GRP", "GUARD_TEST");
//            assertThrows(IllegalStateException.class, () -> service.save(data, false));
//            assertThrows(IllegalStateException.class, () -> service.delete("TEST", "GUARD_TEST"));
//            socket.setIsRunning(false);
//            loop.getChannelGroup().add(channel);
//            assertThrows(IllegalStateException.class, () -> LoopGroupService.requireStopped("GUARD_TEST"));
//            channel.close().syncUninterruptibly();
//            loop.getChannelGroup().remove(channel);
//            LoopGroupService.requireStopped("GUARD_TEST");
//        } finally {
//            channel.finishAndReleaseAll();
//            SocketMain.protocolMap.remove("GUARD_TEST");
//        }
//    }
//
//    @Test
//    public void invalidSettingsAreRejected() {
//        Map<String, Object> data = values();
//        data.put("SOCKET_TY", "HTTP");
//        assertThrows(IllegalArgumentException.class, () -> LoopGroupService.validate(data));
//        Map<String, Object> invalidLength = values();
//        invalidLength.put("MIN_LENG", 2048);
//        assertThrows(IllegalArgumentException.class, () -> LoopGroupService.validate(invalidLength));
//    }
//
//    private static int count(DriverManagerDataSource ds, String table) throws Exception {
//        try (Connection c = ds.getConnection(); Statement s = c.createStatement();
//             ResultSet r = s.executeQuery("SELECT COUNT(*) FROM " + table)) {
//            r.next();
//            return r.getInt(1);
//        }
//    }
//
//    private static Map<String, Object> values() {
//        Map<String, Object> data = LoopGroupService.key("TEST", "TEST_LOOP");
//        data.put("SOCKET_TY", "TCP"); data.put("CONN_TYPE", "KEEP"); data.put("END_POINT_ROLE", "CLIENT");
//        data.put("LOOP_THR_CNT", 1); data.put("WK_THR_CNT", 2);
//        data.put("MAX_LENG", 1024); data.put("MIN_LENG", 4);
//        data.put("HD_ID", ""); data.put("DELIMITER", ""); data.put("WEBSK_PATH", "/");
//        data.put("LOAD_TYPE", "EVENT"); data.put("USE_YN", "N"); data.put("LOG_YN", "Y");
//        return data;
//    }
//
//    public static void main(String[] args) throws Exception {
//        LoopGroupServiceTest test = new LoopGroupServiceTest();
//        test.crudAndRollback();
//        test.runningSocketAndChannelBlockMutations();
//        test.invalidSettingsAreRejected();
//        System.out.println("PASS: loop CRUD, rollback, package isolation, running guards and validation");
//    }
//}
