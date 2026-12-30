package com.peackro.platform.trading;

/** SQLite PRAGMA table_info 결과 한 줄. */
public record TableColumn(int cid, String name, String type, boolean notNull, String defaultValue, boolean primaryKey) {}
