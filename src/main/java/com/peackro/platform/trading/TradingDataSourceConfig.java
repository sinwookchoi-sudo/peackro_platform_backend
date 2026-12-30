package com.peackro.platform.trading;

import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

/**
 * DB 두 개를 쓴다.
 * <ul>
 *   <li>기본(H2): 딜, 로그인, 추천 등 이 앱의 데이터 (JPA)</li>
 *   <li>거래 DB(SQLite, 읽기 전용): trading_volume_up 조회 (MyBatis)</li>
 * </ul>
 * DataSource 를 직접 둘 만들면 스프링 부트 기본 DataSource 가 만들어지지 않으므로 기본 DB도 여기서 만든다.
 */
@Configuration
@MapperScan(basePackageClasses = TradingVolumeMapper.class, sqlSessionFactoryRef = "tradingSqlSessionFactory")
public class TradingDataSourceConfig {

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource")
    public DataSourceProperties dataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.hikari")
    public DataSource dataSource(DataSourceProperties props) {
        return props.initializeDataSourceBuilder().build();
    }

    /** 읽기 전용으로 연다. 파일이 없으면 새로 만들지 않고 조회할 때 오류가 난다. */
    @Bean
    public DataSource tradingDataSource(TradingDbProperties props) {
        SQLiteConfig config = new SQLiteConfig();
        config.setReadOnly(true);
        config.setOpenMode(org.sqlite.SQLiteOpenMode.READONLY);
        SQLiteDataSource ds = new SQLiteDataSource(config);
        ds.setUrl(props.url());
        return ds;
    }

    @Bean
    public SqlSessionFactory tradingSqlSessionFactory(@Qualifier("tradingDataSource") DataSource ds) throws Exception {
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(ds);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver()
                .getResources("classpath:mapper/trading/*.xml"));
        org.apache.ibatis.session.Configuration c = new org.apache.ibatis.session.Configuration();
        c.setMapUnderscoreToCamelCase(true);
        c.setArgNameBasedConstructorAutoMapping(true);
        factory.setConfiguration(c);
        return factory.getObject();
    }
}
