package com.event.clock.data;

import java.time.LocalDate;

/**
 * 某一天某个事件的发生记录。
 * count 表示这一天做了几次；至少为 1。
 */
public final class RecordEntry {
    public final long eventId;
    public final LocalDate date;
    public final int count;

    public RecordEntry(long eventId, LocalDate date, int count) {
        this.eventId = eventId;
        this.date = date;
        this.count = Math.max(1, count);
    }

    public RecordEntry(long eventId, LocalDate date) {
        this(eventId, date, 1);
    }
}
