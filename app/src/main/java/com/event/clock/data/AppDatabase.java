package com.event.clock.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 极简 SQLite 存储：事件 + 日期记录。
 * 所有日期都以 ISO 字符串（yyyy-MM-dd）保存，方便按区间查询。
 * 同一天同一个事件可以出现多次，count 保存次数。
 */
public final class AppDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "riguai.db";
    private static final int DB_VERSION = 3;

    public static final int DEFAULT_EVENT_COLOR = 0xFF8A5A35;

    private static final String TABLE_EVENTS = "events";
    private static final String TABLE_RECORDS = "records";

    public AppDatabase(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_EVENTS + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "emoji TEXT NOT NULL DEFAULT '🌀',"
                + "color INTEGER NOT NULL,"
                + "hidden INTEGER NOT NULL DEFAULT 0,"
                + "sort_order INTEGER NOT NULL DEFAULT 0,"
                + "created_at INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE TABLE " + TABLE_RECORDS + " ("
                + "event_id INTEGER NOT NULL,"
                + "date TEXT NOT NULL,"
                + "count INTEGER NOT NULL DEFAULT 1,"
                + "PRIMARY KEY(event_id, date),"
                + "FOREIGN KEY(event_id) REFERENCES " + TABLE_EVENTS + "(_id) ON DELETE CASCADE"
                + ")");
        db.execSQL("CREATE INDEX idx_records_date ON " + TABLE_RECORDS + "(date)");

        // 默认住客：拉屎。
        ContentValues values = new ContentValues();
        values.put("name", "拉屎");
        values.put("emoji", "💩");
        values.put("color", DEFAULT_EVENT_COLOR);
        values.put("sort_order", 0);
        values.put("created_at", System.currentTimeMillis());
        db.insertOrThrow(TABLE_EVENTS, null, values);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // v1 的旧记录默认算 1 次，升级后可以直接 +1。
            db.execSQL("ALTER TABLE " + TABLE_RECORDS
                    + " ADD COLUMN count INTEGER NOT NULL DEFAULT 1");
        }
        if (oldVersion < 3) {
            // v3：事件可以搬进隐藏栏，默认所有旧事件都在明面上。
            db.execSQL("ALTER TABLE " + TABLE_EVENTS
                    + " ADD COLUMN hidden INTEGER NOT NULL DEFAULT 0");
        }
    }

    public List<Event> getEvents() {
        List<Event> events = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_EVENTS,
                new String[]{"_id", "name", "emoji", "color", "hidden"},
                null, null, null, null,
                "sort_order ASC, _id ASC")) {
            while (cursor.moveToNext()) {
                events.add(new Event(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getInt(3),
                        cursor.getInt(4) != 0
                ));
            }
        }
        return events;
    }

    public int getEventCount() {
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_EVENTS, null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    public Event addEvent(String name, String emoji, int color) {
        SQLiteDatabase db = getWritableDatabase();
        int nextOrder = 0;
        try (Cursor cursor = db.rawQuery(
                "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM " + TABLE_EVENTS, null)) {
            if (cursor.moveToFirst()) {
                nextOrder = cursor.getInt(0);
            }
        }
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("emoji", emoji);
        values.put("color", color);
        values.put("hidden", 0);
        values.put("sort_order", nextOrder);
        values.put("created_at", System.currentTimeMillis());
        long id = db.insertOrThrow(TABLE_EVENTS, null, values);
        return new Event(id, name, emoji, color, false);
    }

    public void updateEvent(long id, String name, String emoji, int color) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("emoji", emoji);
        values.put("color", color);
        getWritableDatabase().update(TABLE_EVENTS, values, "_id = ?", new String[]{String.valueOf(id)});
    }

    public void setEventHidden(long id, boolean hidden) {
        ContentValues values = new ContentValues();
        values.put("hidden", hidden ? 1 : 0);
        getWritableDatabase().update(TABLE_EVENTS, values, "_id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteEvent(long id) {
        getWritableDatabase().delete(TABLE_EVENTS, "_id = ?", new String[]{String.valueOf(id)});
    }

    /**
     * 某天某个事件 +1。
     *
     * @return 增加后的次数。
     */
    public int incrementRecord(long eventId, LocalDate date) {
        SQLiteDatabase db = getWritableDatabase();
        String iso = date.toString();
        db.beginTransaction();
        try {
            int current = getCount(db, eventId, iso);
            if (current <= 0) {
                ContentValues values = new ContentValues();
                values.put("event_id", eventId);
                values.put("date", iso);
                values.put("count", 1);
                db.insertOrThrow(TABLE_RECORDS, null, values);
                db.setTransactionSuccessful();
                return 1;
            }
            ContentValues values = new ContentValues();
            values.put("count", current + 1);
            db.update(TABLE_RECORDS, values, "event_id = ? AND date = ?",
                    new String[]{String.valueOf(eventId), iso});
            db.setTransactionSuccessful();
            return current + 1;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * 某天某个事件 -1；减到 0 时删除这条记录。
     *
     * @return 减少后的次数；0 表示刚刚清空；-1 表示本来就没有记录。
     */
    public int decrementRecord(long eventId, LocalDate date) {
        SQLiteDatabase db = getWritableDatabase();
        String iso = date.toString();
        db.beginTransaction();
        try {
            int current = getCount(db, eventId, iso);
            if (current <= 0) {
                return -1;
            }
            if (current == 1) {
                db.delete(TABLE_RECORDS, "event_id = ? AND date = ?",
                        new String[]{String.valueOf(eventId), iso});
                db.setTransactionSuccessful();
                return 0;
            }
            ContentValues values = new ContentValues();
            values.put("count", current - 1);
            db.update(TABLE_RECORDS, values, "event_id = ? AND date = ?",
                    new String[]{String.valueOf(eventId), iso});
            db.setTransactionSuccessful();
            return current - 1;
        } finally {
            db.endTransaction();
        }
    }

    private int getCount(SQLiteDatabase db, long eventId, String iso) {
        try (Cursor cursor = db.query(
                TABLE_RECORDS,
                new String[]{"count"},
                "event_id = ? AND date = ?",
                new String[]{String.valueOf(eventId), iso},
                null, null, null, "1")) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    /**
     * 查询某一天每个事件各发生了几次。
     */
    public Map<Long, Integer> getRecordCountsForDate(LocalDate date) {
        Map<Long, Integer> counts = new LinkedHashMap<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_RECORDS,
                new String[]{"event_id", "count"},
                "date = ?",
                new String[]{date.toString()},
                null, null, "event_id ASC")) {
            while (cursor.moveToNext()) {
                counts.put(cursor.getLong(0), Math.max(1, cursor.getInt(1)));
            }
        }
        return counts;
    }

    /**
     * 查询闭区间内的记录，按日期升序。
     */
    public List<RecordEntry> getRecords(LocalDate start, LocalDate end) {
        List<RecordEntry> records = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_RECORDS,
                new String[]{"event_id", "date", "count"},
                "date >= ? AND date <= ?",
                new String[]{start.toString(), end.toString()},
                null, null,
                "date ASC, event_id ASC")) {
            while (cursor.moveToNext()) {
                records.add(new RecordEntry(
                        cursor.getLong(0),
                        LocalDate.parse(cursor.getString(1)),
                        cursor.getInt(2)));
            }
        }
        return records;
    }

    public List<RecordEntry> getRecordsForYear(int year) {
        return getRecords(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    /**
     * 查询一整年每个事件的总次数（不是天数）。
     */
    public Map<Long, Integer> getCountsForYear(int year) {
        Map<Long, Integer> counts = new LinkedHashMap<>();
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT event_id, COALESCE(SUM(count), 0) FROM " + TABLE_RECORDS
                        + " WHERE date >= ? AND date <= ? GROUP BY event_id",
                new String[]{year + "-01-01", year + "-12-31"})) {
            while (cursor.moveToNext()) {
                counts.put(cursor.getLong(0), cursor.getInt(1));
            }
        }
        return counts;
    }
}
