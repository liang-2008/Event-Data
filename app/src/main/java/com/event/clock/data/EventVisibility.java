package com.event.clock.data;

import java.util.ArrayList;
import java.util.List;

/**
 * 决定事件能不能出现在明面上。
 *
 * hidden=true 的事件只有在「隐藏开关」打开时才允许出去；
 * 开关关着的时候，它们仍然留在数据库里，只是所有公开界面都不再展示。
 */
public final class EventVisibility {

    private EventVisibility() {
    }

    public static boolean isVisible(Event event, boolean showHidden) {
        return showHidden || !event.hidden;
    }

    public static List<Event> visible(List<Event> events, boolean showHidden) {
        List<Event> visible = new ArrayList<>();
        for (Event event : events) {
            if (isVisible(event, showHidden)) {
                visible.add(event);
            }
        }
        return visible;
    }
}
