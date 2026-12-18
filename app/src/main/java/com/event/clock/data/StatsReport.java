package com.event.clock.data;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 把一堆记录变成可以看的数字，以及一些不太正经的结论。
 */
public final class StatsReport {

    public final YearMonth month;
    public final int year;
    public final int monthTotal;
    public final int yearTotal;
    public final int monthActiveDays;
    public final int yearActiveDays;
    public final Map<Long, Integer> monthCounts;
    public final Map<Long, Integer> yearCounts;
    public final List<Event> eventsByYear;
    public final int longestStreak;
    public final String topWeekday;
    public final String topEventName;
    public final int busiestDayCount;
    public final String busiestDayLabel;
    public final int yearAttendancePercent;
    public final String annualTitle;
    public final String annualTitleDesc;
    public final int[] monthlyTotals;
    public final List<Event> sortedEvents;

    private StatsReport(YearMonth month, int year, int monthTotal, int yearTotal,
                        int monthActiveDays, int yearActiveDays,
                        Map<Long, Integer> monthCounts, Map<Long, Integer> yearCounts,
                        List<Event> sortedEvents, int longestStreak, String topWeekday,
                        String topEventName, int busiestDayCount, String busiestDayLabel,
                        int yearAttendancePercent, String annualTitle, String annualTitleDesc,
                        int[] monthlyTotals) {
        this.month = month;
        this.year = year;
        this.monthTotal = monthTotal;
        this.yearTotal = yearTotal;
        this.monthActiveDays = monthActiveDays;
        this.yearActiveDays = yearActiveDays;
        this.monthCounts = monthCounts;
        this.yearCounts = yearCounts;
        this.sortedEvents = sortedEvents;
        this.eventsByYear = sortedEvents;
        this.longestStreak = longestStreak;
        this.topWeekday = topWeekday;
        this.topEventName = topEventName;
        this.busiestDayCount = busiestDayCount;
        this.busiestDayLabel = busiestDayLabel;
        this.yearAttendancePercent = yearAttendancePercent;
        this.annualTitle = annualTitle;
        this.annualTitleDesc = annualTitleDesc;
        this.monthlyTotals = monthlyTotals;
    }

    public static StatsReport build(YearMonth month, List<Event> events,
                                    List<RecordEntry> yearRecords, LocalDate today) {
        int year = month.getYear();
        Set<LocalDate> monthActive = new HashSet<>();
        Set<LocalDate> yearActive = new HashSet<>();
        Map<Long, Integer> monthCounts = new HashMap<>();
        Map<Long, Integer> yearCounts = new HashMap<>();
        Map<LocalDate, Integer> dayTotals = new HashMap<>();
        Map<DayOfWeek, Integer> weekdayCounts = new EnumMap<>(DayOfWeek.class);
        int[] monthlyTotals = new int[12];
        Set<Long> knownEventIds = new HashSet<>();
        for (Event event : events) {
            knownEventIds.add(event.id);
        }

        int monthTotal = 0;
        int yearTotal = 0;
        for (RecordEntry record : yearRecords) {
            if (!knownEventIds.contains(record.eventId)) {
                // 隐藏事件（或已删除事件）的记录不应该混进公开战报。
                continue;
            }
            LocalDate date = record.date;
            if (date.getYear() != year) {
                continue;
            }
            int amount = Math.max(1, record.count);
            yearTotal += amount;
            yearActive.add(date);
            yearCounts.merge(record.eventId, amount, Integer::sum);
            dayTotals.merge(date, amount, Integer::sum);
            weekdayCounts.merge(date.getDayOfWeek(), amount, Integer::sum);
            monthlyTotals[date.getMonthValue() - 1] += amount;

            if (YearMonth.from(date).equals(month)) {
                monthTotal += amount;
                monthActive.add(date);
                monthCounts.merge(record.eventId, amount, Integer::sum);
            }
        }

        List<Event> sorted = new ArrayList<>(events);
        sorted.sort((a, b) -> Integer.compare(
                yearCounts.getOrDefault(b.id, 0),
                yearCounts.getOrDefault(a.id, 0)));

        int longest = longestStreak(yearActive);

        DayOfWeek topDay = null;
        int topDayCount = -1;
        for (Map.Entry<DayOfWeek, Integer> entry : weekdayCounts.entrySet()) {
            if (entry.getValue() > topDayCount) {
                topDayCount = entry.getValue();
                topDay = entry.getKey();
            }
        }
        String topWeekday = topDay == null ? "—" : weekdayName(topDay);

        String topEventName = "—";
        if (!sorted.isEmpty() && yearCounts.getOrDefault(sorted.get(0).id, 0) > 0) {
            topEventName = sorted.get(0).name;
        }

        LocalDate busiestDate = null;
        int busiestCount = 0;
        for (Map.Entry<LocalDate, Integer> entry : dayTotals.entrySet()) {
            if (entry.getValue() > busiestCount) {
                busiestCount = entry.getValue();
                busiestDate = entry.getKey();
            }
        }
        String busiestLabel = busiestDate == null
                ? "还没有"
                : (busiestDate.getMonthValue() + "月" + busiestDate.getDayOfMonth() + "日");

        int elapsedYearDays = year == today.getYear()
                ? Math.max(1, today.getDayOfYear())
                : (LocalDate.of(year, 12, 31).getDayOfYear());
        int attendance = Math.round(yearActive.size() * 100f / elapsedYearDays);

        String[] title = annualTitle(yearTotal);

        return new StatsReport(month, year, monthTotal, yearTotal,
                monthActive.size(), yearActive.size(),
                monthCounts, yearCounts, sorted, longest, topWeekday,
                topEventName, busiestCount, busiestLabel, attendance,
                title[0], title[1], monthlyTotals);
    }

    private static int longestStreak(Set<LocalDate> activeDates) {
        if (activeDates.isEmpty()) {
            return 0;
        }
        List<LocalDate> dates = new ArrayList<>(activeDates);
        Collections.sort(dates);
        int best = 1;
        int current = 1;
        for (int i = 1; i < dates.size(); i++) {
            if (dates.get(i).equals(dates.get(i - 1).plusDays(1))) {
                current++;
                best = Math.max(best, current);
            } else {
                current = 1;
            }
        }
        return best;
    }

    public static String weekdayName(DayOfWeek day) {
        switch (day) {
            case MONDAY:
                return "周一";
            case TUESDAY:
                return "周二";
            case WEDNESDAY:
                return "周三";
            case THURSDAY:
                return "周四";
            case FRIDAY:
                return "周五";
            case SATURDAY:
                return "周六";
            case SUNDAY:
                return "周日";
            default:
                return "—";
        }
    }

    private static String[] annualTitle(int yearTotal) {
        if (yearTotal == 0) {
            return new String[]{"空白观察员", "还没有留下痕迹。世界暂时安全。"};
        }
        if (yearTotal <= 20) {
            return new String[]{"偶尔出没", "低调得像一位都市传说，但日历记得你。"};
        }
        if (yearTotal <= 60) {
            return new String[]{"日常惯犯", "生活已经留下指纹，且不止一枚。"};
        }
        if (yearTotal <= 120) {
            return new String[]{"节奏大师", "稳定输出，风雨无阻，日历开始有你的形状。"};
        }
        if (yearTotal <= 250) {
            return new String[]{"日怪本怪", "日历已经认识你了，甚至有点怕你。"};
        }
        return new String[]{"人形打卡机", "建议给马桶和日历分别发一份工资。"};
    }

    public String shareText() {
        StringBuilder builder = new StringBuilder();
        builder.append("日怪 · ").append(year).append("年").append(month.getMonthValue()).append("月战报\n");
        builder.append("本月记录 ").append(monthTotal).append(" 次，出勤 ")
                .append(monthActiveDays).append(" 天。\n");
        builder.append("今年一共 ").append(yearTotal).append(" 次，出勤 ")
                .append(yearActiveDays).append(" 天。\n\n");
        if (sortedEvents.isEmpty()) {
            builder.append("还没有事件。空白也是一种记录。\n");
        } else {
            for (Event event : sortedEvents) {
                int m = monthCounts.getOrDefault(event.id, 0);
                int y = yearCounts.getOrDefault(event.id, 0);
                if (m == 0 && y == 0) {
                    continue;
                }
                builder.append(event.emoji).append(' ').append(event.name)
                        .append("：本月 ").append(m).append(" 次 / 今年 ").append(y).append(" 次\n");
            }
        }
        builder.append('\n');
        builder.append("年度称号：").append(annualTitle).append('\n');
        builder.append("最长连续记录：").append(longestStreak).append(" 天\n");
        builder.append("最常出勤：").append(topWeekday).append('\n');
        builder.append("今年出勤率：").append(yearAttendancePercent).append("%\n");
        builder.append("\n—— 用「日怪」记录奇怪的日子。\n");
        builder.append("github.com/liang-2008/Event-Data");
        return builder.toString();
    }
}
