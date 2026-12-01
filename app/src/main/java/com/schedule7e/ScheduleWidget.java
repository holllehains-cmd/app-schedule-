package com.schedule7e;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.Calendar;

public class ScheduleWidget extends AppWidgetProvider {

    static final String ACTION_UPDATE = "com.schedule7e.UPDATE";

    // ── Schedule data ─────────────────────────────────────────────────
    static final String[][][] SCHEDULE = {
        // [0] Вс - пусто
        {},
        // [1] Пн
        {{"13:10","13:45","Физ-ра","с/з 3"},{"13:45","14:20","Англ./Информ.","38/35"},
         {"14:30","15:05","История","40"},{"15:25","16:00","Изо","37"},
         {"16:20","16:55","Математика","24"},{"17:05","17:40","Математика","24"},
         {"17:45","18:20","Физика","27"}},
        // [2] Вт
        {{"13:10","13:50","Литература","37"},{"13:55","14:35","Физ-ра","с/32"},
         {"14:45","15:25","География","42"},{"15:45","16:25","Англ. яз.","38/23"},
         {"16:45","17:25","Русский яз.","24"},{"17:35","18:15","Математика","24"}},
        // [3] Ср
        {{"13:10","13:50","Физ-ра","с/32"},{"13:55","14:35","Математика","24"},
         {"14:45","15:25","География","42"},{"15:45","16:25","Естеств.-науч.","24"},
         {"16:45","17:25","Русский яз.","39"},{"17:35","18:15","Англ./Информ.","23/35"},
         {"18:20","19:00","История","40"}},
        // [4] Чт
        {{"13:55","14:35","Русский яз.","20"},{"14:45","15:25","Труд (Технол.)","26/32"},
         {"15:45","16:25","Труд (Технол.)","26/32"},{"16:45","17:25","Математика","24"},
         {"17:35","18:15","Англ. яз.","38/23"},{"18:20","19:00","Литература","24"}},
        // [5] Пт
        {{"13:55","14:35","Биология","25"},{"14:45","15:25","Математика","24"},
         {"15:45","16:25","Физика","27"},{"16:45","17:25","Музыка","37"},
         {"17:35","18:15","Русский яз.","19"},{"18:20","19:00","История","40"}},
        // [6] Сб - пусто
        {}
    };

    static final String[] DAYS_RU = {"Воскресенье","Понедельник","Вторник","Среда","Четверг","Пятница","Суббота"};

    static int toMin(String t) {
        String[] p = t.split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    static String pad(int n) { return n < 10 ? "0" + n : String.valueOf(n); }

    // ── Update logic ──────────────────────────────────────────────────
    static void updateWidget(Context ctx, AppWidgetManager mgr, int widgetId) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_layout);

        Calendar cal = Calendar.getInstance();
        int dow = cal.get(Calendar.DAY_OF_WEEK) - 1; // 0=вс
        int h = cal.get(Calendar.HOUR_OF_DAY);
        int m = cal.get(Calendar.MINUTE);
        int curMin = h * 60 + m;

        rv.setTextViewText(R.id.tv_day, DAYS_RU[dow]);
        rv.setTextViewText(R.id.tv_clock, pad(h) + ":" + pad(m));

        String[][] lessons = (dow >= 0 && dow < SCHEDULE.length) ? SCHEDULE[dow] : new String[][]{};

        // Find current and next
        int curIdx = -1, nxtIdx = -1;
        for (int i = 0; i < lessons.length; i++) {
            int s = toMin(lessons[i][0]), e = toMin(lessons[i][1]);
            if (curMin >= s && curMin < e) { curIdx = i; break; }
            if (curMin < s && nxtIdx == -1) nxtIdx = i;
        }
        if (curIdx != -1 && nxtIdx == -1 && curIdx + 1 < lessons.length) nxtIdx = curIdx + 1;
        if (curIdx == -1 && nxtIdx == -1 && lessons.length > 0 && curMin < toMin(lessons[0][0])) nxtIdx = 0;

        // Hero card
        if (lessons.length == 0) {
            rv.setTextViewText(R.id.tv_hero_label, "ВЫХОДНОЙ");
            rv.setTextViewText(R.id.tv_hero_name, "Отдыхай 🎉");
            rv.setTextViewText(R.id.tv_hero_time, "");
            rv.setTextViewText(R.id.tv_hero_room, "");
            rv.setTextViewText(R.id.tv_hero_left, "");
        } else if (curIdx != -1) {
            String[] l = lessons[curIdx];
            int end = toMin(l[1]);
            int left = end - curMin;
            int pct = (int)((curMin - toMin(l[0])) * 100.0 / (end - toMin(l[0])));
            rv.setTextViewText(R.id.tv_hero_label, "● СЕЙЧАС");
            rv.setTextViewText(R.id.tv_hero_name, l[2]);
            rv.setTextViewText(R.id.tv_hero_time, l[0] + " – " + l[1]);
            rv.setTextViewText(R.id.tv_hero_room, "каб. " + l[3]);
            rv.setTextViewText(R.id.tv_hero_left, left + " мин · " + pct + "%");
        } else if (nxtIdx != -1) {
            String[] l = lessons[nxtIdx];
            int left = toMin(l[0]) - curMin;
            rv.setTextViewText(R.id.tv_hero_label, "СЛЕДУЮЩИЙ");
            rv.setTextViewText(R.id.tv_hero_name, l[2]);
            rv.setTextViewText(R.id.tv_hero_time, l[0] + " – " + l[1]);
            rv.setTextViewText(R.id.tv_hero_room, "каб. " + l[3]);
            rv.setTextViewText(R.id.tv_hero_left, "через " + left + " мин");
        } else {
            rv.setTextViewText(R.id.tv_hero_label, "");
            rv.setTextViewText(R.id.tv_hero_name, "Уроки закончились ✓");
            rv.setTextViewText(R.id.tv_hero_time, "");
            rv.setTextViewText(R.id.tv_hero_room, "");
            rv.setTextViewText(R.id.tv_hero_left, "");
        }

        // Side: next 3 lessons after current
        int start = curIdx != -1 ? curIdx + 1 : (nxtIdx != -1 ? nxtIdx + 1 : 0);
        int[][] rowIds = {
            {R.id.row1, R.id.r1_time, R.id.r1_name, R.id.r1_room},
            {R.id.row2, R.id.r2_time, R.id.r2_name, R.id.r2_room},
            {R.id.row3, R.id.r3_time, R.id.r3_name, R.id.r3_room},
        };

        rv.setTextViewText(R.id.tv_next_label, "ДАЛЬШЕ");

        for (int i = 0; i < 3; i++) {
            int li = start + i;
            if (li < lessons.length) {
                String[] l = lessons[li];
                rv.setTextViewText(rowIds[i][1], l[0]);
                rv.setTextViewText(rowIds[i][2], l[2]);
                rv.setTextViewText(rowIds[i][3], l[3]);
            } else {
                rv.setTextViewText(rowIds[i][1], "");
                rv.setTextViewText(rowIds[i][2], "");
                rv.setTextViewText(rowIds[i][3], "");
            }
        }

        // Click to refresh
        Intent intent = new Intent(ctx, ScheduleWidget.class);
        intent.setAction(ACTION_UPDATE);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.widget_root, pi);

        mgr.updateAppWidget(widgetId, rv);
    }

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) updateWidget(ctx, mgr, id);
        scheduleNext(ctx);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        if (ACTION_UPDATE.equals(intent.getAction())) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, ScheduleWidget.class));
            for (int id : ids) updateWidget(ctx, mgr, id);
            scheduleNext(ctx);
        }
    }

    static void scheduleNext(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(ctx, ScheduleWidget.class);
        i.setAction(ACTION_UPDATE);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        // Update every minute
        long next = System.currentTimeMillis() + 60 * 1000;
        if (am != null) am.set(AlarmManager.RTC, next, pi);
    }

    @Override
    public void onEnabled(Context ctx) { scheduleNext(ctx); }
}
