package com.event.clock.data;

/**
 * 一个可以被记录在日历上的事件。
 */
public final class Event {
    public final long id;
    public final String name;
    public final String emoji;
    public final int color;
    public final boolean hidden;

    public Event(long id, String name, String emoji, int color) {
        this(id, name, emoji, color, false);
    }

    public Event(long id, String name, String emoji, int color, boolean hidden) {
        this.id = id;
        this.name = name;
        this.emoji = emoji;
        this.color = color;
        this.hidden = hidden;
    }
}
