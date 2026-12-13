//package com.workhelper.api.config;
//
//import com.zaxxer.hikari.HikariDataSource;
//import org.apache.ibatis.session.SqlSessionFactory;
//import org.mybatis.spring.SqlSessionFactoryBean;
//import org.mybatis.spring.SqlSessionTemplate;
//import org.mybatis.spring.boot.autoconfigure.SpringBootVFS;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Qualifier;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.core.io.Resource;
//import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
//import org.springframework.jdbc.datasource.DataSourceTransactionManager;
//
//import javax.sql.DataSource;
//
//
//@Configuration
////@MapperScan(value = { "sfaas.wpms.vcc.**.mapper", "sfaas.sqlMapStore.mapper" })
//public class DbConfig {
//
//	Logger logger = LoggerFactory.getLogger(DbConfig.class);
//
//    // ================= socket ==================
//
//	@Value("${sk.database.type}")
//    private String db1Type;
//
//    @Value("${sk.datasource.url}")
//    private String db1Url;
//
//    @Value("${sk.datasource.driverClassName}")
//    private String db1DriverClassName;
//
//    @Value("${sk.datasource.username}")
//    private String db1Username;
//
//    @Value("${sk.datasource.maxpool}")
//    private int db1MaxPool;
//
//    @Value("${sk.datasource.password}")
//    private String db1Password;
//
//    // H2 최초 생성 시 데이터를 복사해올 SQLite 파일 (비우면 스키마만 생성)
//    @Value("${sk.h2.import-sqlite:}")
//    private String h2ImportSqlite;
//
//    // ================= production ==================
//    @Value("${prod.database.type}")
//    private String prodType;
//
//    @Value("${mybatis.config-location}")
//    private String configFile;
//
//    @Value("${project.name}")
//    private String projectName;
//    @Value("${spring.datasource.driverClassName}") // jpa,normal ,defualt:normal
//    private String driverClassName;
//    @Value("${spring.datasource.url}") // jpa,normal ,defualt:normal
//    private String url;
//    @Value("${spring.datasource.username}") // jpa,normal ,defualt:normal
//    private String username;
//    @Value("${spring.datasource.password}") // jpa,normal ,defualt:normal
//    private String password;
//
//    @Value("${spring.datasource.hikari.maximum-pool-size}") // jpa,normal ,defualt:normal
//    private int maxPoolSize;
//
//    // ================= production ==================
//
//    @Bean(name = "skDataSource")
//    public DataSource skDataSource() {
//        HikariDataSource ds = new HikariDataSource();
//        ds.setDriverClassName(db1DriverClassName);
//        ds.setJdbcUrl(db1Url);
//        ds.setUsername(db1Username);
//        ds.setPassword("");
//        ds.setMaximumPoolSize(db1MaxPool);   // 최대 커넥션
//        ds.setMinimumIdle(1);        // 최소 유지
//        ds.setConnectionTimeout(30000);
//        ds.setPoolName("Hikari-Socket");
//        if ("h2".equals(db1Type)) {
//            H2Initializer.init(ds, h2ImportSqlite);
//        }
//        return ds;
//    }
//
//    @Bean(name = "skSqlSessionFactory")
//    public SqlSessionFactory skSqlSessionFactory(@Qualifier("skDataSource") DataSource dataSource) throws Exception {
//        SqlSessionFactoryBean sessionFactory = new SqlSessionFactoryBean();
//        String path ="";
//        if("tibero".equals(db1Type)) {
//            path = "classpath:database/tibero/**/*.xml";
//        }else if("oracle".equals(db1Type)) {
//            path = "classpath:database/oracle/**/*.xml";
//        }else if("h2".equals(db1Type)) {
//            path = "classpath:database/h2/**/*.xml";
//        }else {
//        	path = "classpath:database/sqlite/**/*.xml";
//        }
//        sessionFactory.setDataSource(dataSource);
//        sessionFactory.setVfs(SpringBootVFS.class);
//        Resource configRes = new PathMatchingResourcePatternResolver().getResource(configFile);
//        logger.info("[SERVICE DB mapper path] :: "+path);
//        Resource[] mapperPath = new PathMatchingResourcePatternResolver().getResources(path);
//        sessionFactory.setConfigLocation(configRes);
//        sessionFactory.setMapperLocations(mapperPath);
//
//        for (Resource resource : mapperPath) {
//            logger.info("Loaded Mapper XML: {}", resource.getURL());
//        }
//
//
//        return sessionFactory.getObject();
//    }
//
//    @Bean(name = "skSqlSessionTemplate")
//    public SqlSessionTemplate skSqlSessionTemplate(@Qualifier("skSqlSessionFactory") SqlSessionFactory sqlSessionFactory) {
//        return new SqlSessionTemplate(sqlSessionFactory);
////        @Autowired  dao 에서 이처럼 주입해서 사용
////        @Qualifier("skSqlSessionTemplate")
////        private SqlSessionTemplate sqlSession;
//    }
//
//    @Bean(name = "skTransactionManager")
//    public DataSourceTransactionManager skTransactionManager(@Qualifier("skDataSource") DataSource dataSource) {
//        return new DataSourceTransactionManager(dataSource);
//    }
//
//    // 운영 디비
//    @Bean(name = "prodDataSource")
//    public DataSource prodDataSource() {
//        HikariDataSource ds = new HikariDataSource();
//        ds.setDriverClassName(driverClassName);
//        ds.setUsername(username);
//        ds.setJdbcUrl(url);
//        ds.setPassword(password);
////        ds.setDriverClassName("oracle.jdbc.OracleDriver");
////        ds.setUsername("KMI");
////        ds.setJdbcUrl("jdbc:oracle:thin:@dev.teia.co.kr:1521:orcl");
////        ds.setPassword("smartkmi1!");
////        ds.setJdbcUrl("jdbc:oracle:thin:@10.110.26.31:1521:orcl");
////        ds.setPassword("smartkmi");
//
//        // 🔥 커넥션 풀 (운영 기준)
//        ds.setMaximumPoolSize(maxPoolSize);     // 트래픽 따라 20~50 조정
//        ds.setMinimumIdle(3);
//
//        // 타임아웃
//        ds.setConnectionTimeout(30000); // 30초
//        ds.setIdleTimeout(600000);      // 10분
//        ds.setMaxLifetime(1800000);     // 30분 (DB timeout보다 짧게)
//        ds.setValidationTimeout(5000);
//        //ds.setConnectionTestQuery("SELECT 1 FROM DUAL");
//        ds.setPoolName("Hikari-Prod");
//        if ("h2".equals(prodType)) {
//            H2Initializer.init(ds, h2ImportSqlite);
//        }
//        return ds;
//    }
//
//    @Bean(name = "prodSqlSessionFactory")
//    public SqlSessionFactory prodSqlSessionFactory(@Qualifier("prodDataSource") DataSource dataSource) throws Exception {
//        SqlSessionFactoryBean sessionFactory = new SqlSessionFactoryBean();
//        String path ="";
//        path = "classpath:database/"+prodType+"/**/*.xml";
//        sessionFactory.setDataSource(dataSource);
//        sessionFactory.setVfs(SpringBootVFS.class);
//        Resource configRes = new PathMatchingResourcePatternResolver().getResource(configFile);
//        logger.info("[PROD DB mapper path] :: "+path);
//        Resource[] mapperPath = new PathMatchingResourcePatternResolver().getResources(path);
//        sessionFactory.setConfigLocation(configRes);
//        sessionFactory.setMapperLocations(mapperPath);
//        return sessionFactory.getObject();
//    }
//
//    @Bean(name = "prodSqlSessionTemplate")
//    public SqlSessionTemplate prodSqlSessionTemplate(@Qualifier("prodSqlSessionFactory") SqlSessionFactory sqlSessionFactory) {
//        return new SqlSessionTemplate(sqlSessionFactory);
////        @Autowired  dao 에서 이처럼 주입해서 사용
////        @Qualifier("skSqlSessionTemplate")
////        private SqlSessionTemplate sqlSession;
//    }
//
//    @Bean(name = "prodTransactionManager")
//    public DataSourceTransactionManager prodTransactionManager(@Qualifier("prodDataSource") DataSource dataSource) {
//        return new DataSourceTransactionManager(dataSource);
//    }
//
//}
