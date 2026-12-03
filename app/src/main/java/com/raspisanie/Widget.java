package com.raspisanie;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Widget extends AppWidgetProvider {

    static final String[][] SUBJ = {
        {"Классный час", "Алгебра", "Русская литература", "Физкультура", "Всемирная история", "Химия", "Казахский язык и литература"},
        {"Казахский язык и литература", "Биология", "Английский язык", "Физкультура", "Алгебра", "Русский язык", "Химия"},
        {"Всемирная история", "География", "История Казахстана", "Геометрия", "Казахский язык и литература", "Человек. Общество. Право", "Русская литература", "Спец. закон и порядок"},
        {"НВП", "Физика", "Русский язык", "Английский язык", "Казахский язык и литература", "Русская литература", "Информатика"},
        {"Физика", "Английский язык", "Казахский язык и литература", "Физкультура", "История Казахстана", "Алгебра", "Биология"}
    };
    static final String[] MON = {"08:00-08:20", "08:25-09:05", "09:15-09:55", "10:00-10:40", "10:50-11:30", "11:35-12:15", "12:20-13:00"};
    static final String[] TUE = {"08:00-08:40", "08:45-09:25", "09:35-10:15", "10:20-11:00", "11:10-11:50", "11:55-12:35", "12:40-13:20", "13:25-14:05"};
    static final String[] FULL = {"в понедельник", "во вторник", "в среду", "в четверг", "в пятницу"};
    static final String[] SHORT = {"пн", "вт", "ср", "чт", "пт"};

    static class Lesson {
        String name, room;
        int s, e, day, off;
    }

    static String room(String n) {
        if (n.equals("Физика")) return "каб. 11";
        if (n.equals("Химия")) return "каб. 37";
        if (n.equals("Информатика")) return "каб. 34";
        return "каб. 24";
    }

    static String emoji(String n) {
        String l = n.toLowerCase();
        if (l.contains("физкультура")) return "⚽";
        if (l.equals("физика")) return "⚛️";
        if (l.contains("истори")) return "🏛";
        if (l.contains("хим")) return "🧪";
        if (l.contains("информ")) return "💻";
        if (l.contains("алгебра") || l.contains("геометр")) return "📐";
        if (l.contains("биолог")) return "🧬";
        if (l.contains("геогр")) return "🌍";
        if (l.contains("язык") || l.contains("литер")) return "📖";
        if (l.contains("нвп") || l.contains("спец")) return "🛡";
        return "📘";
    }

    static int mins(String t) {
        return Integer.parseInt(t.substring(0, 2)) * 60 + Integer.parseInt(t.substring(3, 5));
    }

    static String fmt(int m) {
        return String.format("%02d:%02d", m / 60, m % 60);
    }

    static List<Lesson> lessons(int day) {
        List<Lesson> r = new ArrayList<>();
        if (day < 0 || day > 4) return r;
        String[] times = day == 0 ? MON : TUE;
        for (int i = 0; i < SUBJ[day].length && i < times.length; i++) {
            Lesson l = new Lesson();
            l.name = SUBJ[day][i];
            l.room = room(l.name);
            l.s = mins(times[i].substring(0, 5));
            l.e = mins(times[i].substring(6, 11));
            l.day = day;
            r.add(l);
        }
        return r;
    }

    static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        Calendar cal = Calendar.getInstance();
        int now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        int today = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;

        List<Lesson> todays = lessons(today);
        Lesson cur = null;
        for (Lesson l : todays) if (l.s <= now && now < l.e) cur = l;

        List<Lesson> up = new ArrayList<>();
        for (int off = 0; off < 8 && up.size() < 2; off++) {
            for (Lesson l : lessons((today + off) % 7)) {
                if (up.size() >= 2) break;
                if (off > 0 || l.s > now) {
                    l.off = off;
                    up.add(l);
                }
            }
        }

        if (up.size() > 0) {
            Lesson l = up.get(0);
            v.setTextViewText(R.id.tvNext, emoji(l.name) + " " + l.name);
            v.setTextViewText(R.id.tvRoom, l.room);
            v.setTextViewText(R.id.tvTime, fmt(l.s) + " – " + fmt(l.e));
            String in;
            if (l.off == 0) {
                int d = l.s - now;
                in = d < 60 ? "через " + d + " мин" : "через " + (d / 60) + " ч " + (d % 60) + " мин";
            } else if (l.off == 1) {
                in = "завтра";
            } else {
                in = FULL[l.day];
            }
            v.setTextViewText(R.id.tvIn, in);
        } else {
            v.setTextViewText(R.id.tvNext, "Нет уроков");
            v.setTextViewText(R.id.tvRoom, "");
            v.setTextViewText(R.id.tvTime, "");
            v.setTextViewText(R.id.tvIn, "");
        }

        if (cur != null) {
            v.setTextViewText(R.id.tvNow, emoji(cur.name) + " " + cur.name);
            v.setTextViewText(R.id.tvNowSub, "до " + fmt(cur.e) + " · " + cur.room);
        } else {
            boolean between = !todays.isEmpty() && now >= todays.get(0).s
                    && now < todays.get(todays.size() - 1).e;
            v.setTextViewText(R.id.tvNow, between ? "Перемена" : "Свободно");
            v.setTextViewText(R.id.tvNowSub, "");
        }

        if (up.size() > 1) {
            Lesson l = up.get(1);
            v.setTextViewText(R.id.tvLater, emoji(l.name) + " " + l.name);
            String when = l.off == 0 ? fmt(l.s) : SHORT[l.day] + " " + fmt(l.s);
            v.setTextViewText(R.id.tvLaterSub, when + " · " + l.room);
        } else {
            v.setTextViewText(R.id.tvLater, "—");
            v.setTextViewText(R.id.tvLaterSub, "");
        }
        return v;
    }

    static PendingIntent tick(Context c) {
        Intent i = new Intent(c, Widget.class).setAction("TICK");
        return PendingIntent.getBroadcast(c, 0, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void update(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, Widget.class));
        if (ids.length == 0) return;
        m.updateAppWidget(ids, build(c));
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long t = System.currentTimeMillis();
        long next = t + (60000 - t % 60000) + 1000;
        am.setAndAllowWhileIdle(AlarmManager.RTC, next, tick(c));
    }

    @Override
    public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        if ("TICK".equals(i.getAction())) update(c);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        update(c);
    }

    @Override
    public void onDisabled(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(tick(c));
    }
}
