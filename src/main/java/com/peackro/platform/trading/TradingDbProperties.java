package com.peackro.platform.trading;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 거래량 데이터(trading_volume_up)가 있는 SQLite DB.
 *
 * @param url JDBC URL (환경변수 TRADING_DB_URL). 기본값은 DBeaver 샘플 DB(Chinook.db) 위치
 */
@ConfigurationProperties(prefix = "app.trading.datasource")
public record TradingDbProperties(String url) {

    public TradingDbProperties {
        if (url == null || url.isBlank()) {
            url = "jdbc:sqlite:" + System.getProperty("user.home")
                    + "/AppData/Roaming/DBeaverData/workspace6/.metadata/sample-database-sqlite-1/Chinook.db";
        }
    }
}
