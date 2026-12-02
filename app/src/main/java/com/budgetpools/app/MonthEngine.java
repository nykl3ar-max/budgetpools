package com.budgetpools.app;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Financial month calculation, month rollover and automatic booking of income and fixed costs. */
public class MonthEngine {

    public static Calendar startOf(long ts, int startDay) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(ts);
        int day = startDay;
        int max = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        if (day > max) {
            day = max;
        }
        if (cal.get(Calendar.DAY_OF_MONTH) < day) {
            cal.add(Calendar.MONTH, -1);
        }
        cal.set(Calendar.DAY_OF_MONTH, Math.min(day, cal.getActualMaximum(Calendar.DAY_OF_MONTH)));
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal;
    }

    public static String key(long ts, int startDay) {
        Calendar cal = startOf(ts, startDay);
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
    }

    public static String currentKey(Context c) {
        return key(System.currentTimeMillis(), Prefs.monthStart(c));
    }

    /** Key of the financial month shifted by the given number of months. */
    public static String keyForOffset(Context c, int offset) {
        Calendar cal = startOf(System.currentTimeMillis(), Prefs.monthStart(c));
        cal.add(Calendar.MONTH, offset);
        return String.format(Locale.US, "%04d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
    }

    public static String labelForOffset(Context c, int offset) {
        Calendar cal = startOf(System.currentTimeMillis(), Prefs.monthStart(c));
        cal.add(Calendar.MONTH, offset);
        Locale locale = c.getResources().getConfiguration().getLocales().get(0);
        if (locale == null) {
            locale = Locale.getDefault();
        }
        SimpleDateFormat format = new SimpleDateFormat("LLLL yyyy", locale);
        String text = format.format(new Date(cal.getTimeInMillis()));
        if (!text.isEmpty()) {
            text = text.substring(0, 1).toUpperCase(locale) + text.substring(1);
        }
        return text;
    }

    public static String label(Context c) {
        Calendar cal = startOf(System.currentTimeMillis(), Prefs.monthStart(c));
        Locale locale = c.getResources().getConfiguration().getLocales().get(0);
        SimpleDateFormat f = new SimpleDateFormat("LLLL yyyy", locale == null ? Locale.getDefault() : locale);
        String text = f.format(new Date(cal.getTimeInMillis()));
        if (!text.isEmpty()) {
            text = text.substring(0, 1).toUpperCase(locale == null ? Locale.getDefault() : locale) + text.substring(1);
        }
        return text;
    }

    public static String monthKeyOf(long ts, Context c) {
        return key(ts, Prefs.monthStart(c));
    }

    /** Days left in the current financial month, at least one. */
    public static int remainingDays(Context c) {
        Calendar start = startOf(System.currentTimeMillis(), Prefs.monthStart(c));
        Calendar next = (Calendar) start.clone();
        next.add(Calendar.MONTH, 1);
        long diff = next.getTimeInMillis() - System.currentTimeMillis();
        int days = (int) Math.ceil(diff / (double) (24L * 60L * 60L * 1000L));
        return Math.max(1, days);
    }

    /**
     * Runs the month transition once per new financial month: resets or carries
     * over pools, books the fixed income and deducts automatic fixed costs.
     */
    public static void ensure(Context c) {
        Db db = Db.get(c);
        String current = currentKey(c);
        String last = Prefs.lastMonth(c);
        if (last == null || last.isEmpty()) {
            Prefs.setLastMonth(c, current);
            return;
        }
        if (last.equals(current)) {
            return;
        }
        if (last.compareTo(current) > 0) {
            // Stored month is ahead (clock or start-day change): adopt it without a reset.
            Prefs.setLastMonth(c, current);
            return;
        }
        final boolean globalRollover = Prefs.rolloverGlobal(c);
        final boolean globalAuto = Prefs.autoFixed(c);
        // One transaction covers pools, income, reset and all fixed costs. A
        // process death can never leave a half-applied month behind.
        db.transaction(new Runnable() {
            @Override
            public void run() {
                for (Pool p : db.pools()) {
                    boolean carry = p.rollover == 1 || (p.rollover == -1 && globalRollover);
                    if (!carry) {
                        db.setPoolBalance(p.id, p.budget);
                    }
                }
                long now = System.currentTimeMillis();
                long monthStart = startOf(now, Prefs.monthStart(c)).getTimeInMillis();
                if ("fixed".equals(Prefs.incomeMode(c)) && Prefs.incomeAmount(c) > 0
                        && !current.equals(Prefs.incomeBookedMonth(c))) {
                    db.addEntry("income", Prefs.incomeAmount(c), 0, 0,
                            db.categoryIdByPreset("salary"),
                            c.getString(R.string.auto_income_note), monthStart);
                    Prefs.setIncomeBookedMonth(c, current);
                }
                // First clear last month's paid state. Automatic costs are then
                // booked again and receive both paid_month and their new ledger
                // link; manual ones stay open until the user pays them.
                db.clearPaidMonths();
                for (FixedCost f : db.fixedCosts()) {
                    boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
                    if (!automatic || f.amount <= 0) {
                        continue;
                    }
                    long entryId = 0;
                    // Fixed costs without a pool are covered by the free buffer,
                    // so they never produce a pool expense (counted twice).
                    if (f.poolId > 0) {
                        Pool pool = db.pool(f.poolId);
                        long categoryId = pool == null ? 0 : pool.categoryId;
                        entryId = db.addEntry("expense", f.amount, f.poolId, 0,
                                categoryId,
                                c.getString(R.string.auto_fixed_note, f.name), monthStart);
                    }
                    db.markFixedPaid(f.id, current, entryId);
                }
                Prefs.setLastMonth(c, current);
            }
        });
    }
}
