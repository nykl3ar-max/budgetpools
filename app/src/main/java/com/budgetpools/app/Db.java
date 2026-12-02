package com.budgetpools.app;

import android.content.ContentValues;
import android.content.Context;
import android.content.res.Configuration;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Local SQLite storage. No financial data leaves the device; this is the
 * single source of truth for pools, entries, fixed costs and settings.
 */
public class Db extends SQLiteOpenHelper {

    private static final String NAME = "budgetpools.db";
    private static final int VERSION = 7;
    private static Db instance;

    private final Context ctx;

    public static synchronized Db get(Context c) {
        if (instance == null) {
            instance = new Db(c.getApplicationContext());
        }
        return instance;
    }

    private Db(Context c) {
        super(c, NAME, null, VERSION);
        this.ctx = c;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE settings (k TEXT PRIMARY KEY, v TEXT)");
        db.execSQL("CREATE TABLE pools ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, budget INTEGER NOT NULL DEFAULT 0,"
                + " balance INTEGER NOT NULL DEFAULT 0, color INTEGER NOT NULL DEFAULT 0,"
                + " rollover INTEGER NOT NULL DEFAULT -1, category_id INTEGER NOT NULL DEFAULT 0,"
                + " goal INTEGER NOT NULL DEFAULT 0, pos INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE entries ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, amount INTEGER NOT NULL,"
                + " pool_id INTEGER NOT NULL DEFAULT 0, dst_pool_id INTEGER NOT NULL DEFAULT 0,"
                + " category_id INTEGER NOT NULL DEFAULT 0, note TEXT, ts INTEGER NOT NULL, month_key TEXT,"
                + " parent_id INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE fixed_costs ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, amount INTEGER NOT NULL,"
                + " pool_id INTEGER NOT NULL DEFAULT 0, auto INTEGER NOT NULL DEFAULT -1, paid_month TEXT,"
                + " paid_entry_id INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE categories ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, name_de TEXT NOT NULL, name_en TEXT NOT NULL,"
                + " preset_key TEXT, kind TEXT NOT NULL DEFAULT 'expense',"
                + " hidden INTEGER NOT NULL DEFAULT 0, pos INTEGER NOT NULL DEFAULT 0)");
        seedCategories(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE pools ADD COLUMN category_id INTEGER NOT NULL DEFAULT 0");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE pools ADD COLUMN goal INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE fixed_costs ADD COLUMN paid_entry_id INTEGER NOT NULL DEFAULT 0");
        }
        if (oldVersion < 4) {
            db.execSQL("INSERT INTO categories (name_de, name_en, preset_key, hidden, pos)"
                    + " SELECT 'Kleidung', 'Clothing', 'clothing', 0, 5"
                    + " WHERE NOT EXISTS (SELECT 1 FROM categories WHERE preset_key='clothing')");
        }
        if (oldVersion < 5) {
            db.execSQL("INSERT INTO categories (name_de, name_en, preset_key, hidden, pos)"
                    + " SELECT 'Drogerie', 'Drugstore', 'drugstore', 0, 6"
                    + " WHERE NOT EXISTS (SELECT 1 FROM categories WHERE preset_key='drugstore')");
            db.execSQL("INSERT INTO categories (name_de, name_en, preset_key, hidden, pos)"
                    + " SELECT 'Rücklagen', 'Reserve', 'reserve', 0, 7"
                    + " WHERE NOT EXISTS (SELECT 1 FROM categories WHERE preset_key='reserve')");
        }
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE categories ADD COLUMN kind TEXT NOT NULL DEFAULT 'expense'");
            seedIncomeCategories(db);
        }
        if (oldVersion < 7) {
            db.execSQL("ALTER TABLE entries ADD COLUMN parent_id INTEGER NOT NULL DEFAULT 0");
        }
    }

    private static void seedCategories(SQLiteDatabase db) {
        String[][] presets = {
                {"fuel", "Tanken", "Fuel"},
                {"groceries", "Lebensmittel", "Groceries"},
                {"tobacco", "Tabak", "Tobacco"},
                {"leisure", "Freizeit", "Leisure"},
                {"subscriptions", "Abos", "Subscriptions"},
                {"clothing", "Kleidung", "Clothing"},
                {"drugstore", "Drogerie", "Drugstore"},
                {"reserve", "Rücklagen", "Reserve"}
        };
        for (int i = 0; i < presets.length; i++) {
            ContentValues v = new ContentValues();
            v.put("name_de", presets[i][1]);
            v.put("name_en", presets[i][2]);
            v.put("preset_key", presets[i][0]);
            v.put("kind", "expense");
            v.put("hidden", 0);
            v.put("pos", i);
            db.insert("categories", null, v);
        }
        seedIncomeCategories(db);
    }

    private static void seedIncomeCategories(SQLiteDatabase db) {
        String[][] incomePresets = {
                {"salary", "Gehalt", "Salary"},
                {"side_job", "Nebenjob", "Side job"},
                {"deposit_return", "Pfand", "Bottle deposit"},
                {"refund", "Rückzahlung", "Refund"},
                {"gift", "Geschenk", "Gift"}
        };
        for (int i = 0; i < incomePresets.length; i++) {
            db.execSQL("INSERT INTO categories (name_de, name_en, preset_key, kind, hidden, pos)"
                    + " SELECT ?, ?, ?, 'income', 0, ?"
                    + " WHERE NOT EXISTS (SELECT 1 FROM categories WHERE preset_key=?)",
                    new Object[]{incomePresets[i][1], incomePresets[i][2], incomePresets[i][0],
                            20 + i, incomePresets[i][0]});
        }
    }

    // ---------------------------------------------------------------- settings

    public String get(String key, String def) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT v FROM settings WHERE k=?", new String[]{key})) {
            if (c.moveToFirst()) {
                String v = c.getString(0);
                return v == null ? def : v;
            }
        }
        return def;
    }

    public void put(String key, String value) {
        ContentValues v = new ContentValues();
        v.put("k", key);
        v.put("v", value);
        getWritableDatabase().insertWithOnConflict("settings", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public long getLong(String key, long def) {
        String v = get(key, null);
        if (v == null) {
            return def;
        }
        try {
            return Long.parseLong(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public void putLong(String key, long value) {
        put(key, Long.toString(value));
    }

    public java.util.LinkedHashMap<String, String> allSettings() {
        java.util.LinkedHashMap<String, String> out = new java.util.LinkedHashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT k, v FROM settings", null)) {
            while (c.moveToNext()) {
                out.put(c.getString(0), c.getString(1));
            }
        }
        return out;
    }

    public boolean getBool(String key, boolean def) {
        String v = get(key, null);
        if (v == null) {
            return def;
        }
        return "1".equals(v);
    }

    public void putBool(String key, boolean value) {
        put(key, value ? "1" : "0");
    }

    // ------------------------------------------------------------------- pools

    public List<Pool> pools() {
        List<Pool> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id, name, budget, balance, color, rollover, category_id, goal, pos"
                        + " FROM pools ORDER BY pos, _id", null)) {
            while (c.moveToNext()) {
                Pool p = new Pool();
                p.id = c.getLong(0);
                p.name = c.getString(1);
                p.budget = c.getLong(2);
                p.balance = c.getLong(3);
                p.color = c.getInt(4);
                p.rollover = c.getInt(5);
                p.categoryId = c.getLong(6);
                p.goal = c.getLong(7);
                p.pos = c.getInt(8);
                out.add(p);
            }
        }
        return out;
    }

    public Pool pool(long id) {
        for (Pool p : pools()) {
            if (p.id == id) {
                return p;
            }
        }
        return null;
    }

    public long insertPool(Pool p) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = poolValues(p);
        v.put("pos", count("pools"));
        return db.insert("pools", null, v);
    }

    public void updatePool(Pool p) {
        ContentValues v = poolValues(p);
        getWritableDatabase().update("pools", v, "_id=?", new String[]{Long.toString(p.id)});
    }

    private ContentValues poolValues(Pool p) {
        ContentValues v = new ContentValues();
        v.put("name", p.name);
        v.put("budget", p.budget);
        v.put("balance", p.balance);
        v.put("color", p.color);
        v.put("rollover", p.rollover);
        v.put("category_id", p.categoryId);
        v.put("goal", p.goal);
        return v;
    }

    public void deletePool(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // Transfers involving this pool must be unwound on the surviving side,
            // otherwise the other pool would keep or lose money without a record.
            try (Cursor c = db.rawQuery(
                    "SELECT pool_id, dst_pool_id, amount FROM entries"
                            + " WHERE type='transfer' AND (pool_id=? OR dst_pool_id=?)",
                    new String[]{Long.toString(id), Long.toString(id)})) {
                while (c.moveToNext()) {
                    long source = c.getLong(0);
                    long dest = c.getLong(1);
                    long amount = c.getLong(2);
                    if (source == id && dest != id) {
                        addBalance(db, dest, -amount);
                    } else if (dest == id && source != id) {
                        addBalance(db, source, amount);
                    }
                }
            }
            // Cash bookings made for entries of this pool would stay orphaned.
            db.delete("entries", "parent_id IN (SELECT _id FROM entries"
                            + " WHERE pool_id=? OR dst_pool_id=?)",
                    new String[]{Long.toString(id), Long.toString(id)});
            db.delete("entries", "pool_id=? OR dst_pool_id=?",
                    new String[]{Long.toString(id), Long.toString(id)});
            // Linked fixed costs stay, but their booking just disappeared: they are
            // open again for this month instead of pretending to be paid.
            ContentValues v = new ContentValues();
            v.put("pool_id", 0);
            v.put("paid_month", "");
            v.put("paid_entry_id", 0);
            db.update("fixed_costs", v, "pool_id=?", new String[]{Long.toString(id)});
            db.delete("pools", "_id=?", new String[]{Long.toString(id)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void setPoolBalance(long id, long balance) {
        ContentValues v = new ContentValues();
        v.put("balance", balance);
        getWritableDatabase().update("pools", v, "_id=?", new String[]{Long.toString(id)});
    }

    public void setPoolBudget(long id, long budget) {
        ContentValues v = new ContentValues();
        v.put("budget", budget);
        getWritableDatabase().update("pools", v, "_id=?", new String[]{Long.toString(id)});
    }

    public long totalBudget() {
        long sum = 0;
        for (Pool p : pools()) {
            sum += p.budget;
        }
        return sum;
    }

    public long totalBalance() {
        long sum = 0;
        for (Pool p : pools()) {
            sum += p.balance;
        }
        return sum;
    }

    // ----------------------------------------------------------------- entries

    /** Runs a group of writes as one transaction; nested addEntry calls participate. */
    public void transaction(Runnable body) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            body.run();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public long addEntry(String type, long amount, long poolId, long dstPoolId, long categoryId,
                         String note, long ts) {
        return addEntry(type, amount, poolId, dstPoolId, categoryId, note, ts, 0);
    }

    public long addEntry(String type, long amount, long poolId, long dstPoolId, long categoryId,
                         String note, long ts, long parentId) {
        SQLiteDatabase db = getWritableDatabase();
        long id = 0;
        ContentValues v = new ContentValues();
        v.put("type", type);
        v.put("amount", amount);
        v.put("pool_id", poolId);
        v.put("dst_pool_id", dstPoolId);
        v.put("category_id", categoryId);
        v.put("note", note);
        v.put("ts", ts);
        v.put("parent_id", parentId);
        v.put("month_key", MonthEngine.key(ts, Prefs.monthStart(ctx)));
        db.beginTransaction();
        try {
            id = db.insertOrThrow("entries", null, v);
            applyEffect(db, type, amount, poolId, dstPoolId);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return id;
    }

    private void applyEffect(SQLiteDatabase db, String type, long amount, long poolId, long dstPoolId) {
        if ("expense".equals(type) || "saving".equals(type)) {
            addBalance(db, poolId, -amount);
        } else if ("transfer".equals(type)) {
            addBalance(db, poolId, -amount);
            addBalance(db, dstPoolId, amount);
        }
        // income adds to total income only; cash_in/cash_out move the separate cash balance.
    }

    private void addBalance(SQLiteDatabase db, long poolId, long delta) {
        if (poolId <= 0) {
            return;
        }
        db.execSQL("UPDATE pools SET balance = balance + ? WHERE _id = ?", new Object[]{delta, poolId});
    }

    public void deleteEntry(long id) {
        SQLiteDatabase db = getWritableDatabase();
        Tx t = entry(id);
        if (t == null) {
            return;
        }
        db.beginTransaction();
        try {
            // A cash side belongs to its expense and goes with it.
            // Deleting a generated fixed-cost expense must reopen the fixed cost
            // instead of leaving a paid marker without a ledger entry.
            ContentValues fixed = new ContentValues();
            fixed.put("paid_month", "");
            fixed.put("paid_entry_id", 0);
            db.update("fixed_costs", fixed, "paid_entry_id=?",
                    new String[]{Long.toString(id)});
            db.delete("entries", "parent_id=?", new String[]{Long.toString(id)});
            db.delete("entries", "_id=?", new String[]{Long.toString(id)});
            reverseEffect(db, t);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Rewrites a booking in place: old effect out, new values and effect in. */
    public void replaceEntry(long id, String type, long amount, long poolId, long dstPoolId,
                             long categoryId, String note, long ts) {
        Tx old = entry(id);
        if (old == null) {
            return;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            reverseEffect(db, old);
            ContentValues v = new ContentValues();
            v.put("type", type);
            v.put("amount", amount);
            v.put("pool_id", poolId);
            v.put("dst_pool_id", dstPoolId);
            v.put("category_id", categoryId);
            v.put("note", note);
            v.put("ts", ts);
            v.put("month_key", MonthEngine.key(ts, Prefs.monthStart(ctx)));
            db.update("entries", v, "_id=?", new String[]{Long.toString(id)});
            applyEffect(db, type, amount, poolId, dstPoolId);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void reverseEffect(SQLiteDatabase db, Tx t) {
        if ("expense".equals(t.type) || "saving".equals(t.type)) {
            addBalance(db, t.poolId, t.amount);
        } else if ("transfer".equals(t.type)) {
            addBalance(db, t.poolId, t.amount);
            addBalance(db, t.dstPoolId, -t.amount);
        }
    }

    /** Cash side of an expense, 0 when it was paid from the account. */
    public long cashChildId(long parentId) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id FROM entries WHERE parent_id=? AND type='cash_out' LIMIT 1",
                new String[]{Long.toString(parentId)})) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        return 0;
    }

    public Tx entry(long id) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id, type, amount, pool_id, dst_pool_id, category_id, note, ts, month_key, parent_id"
                        + " FROM entries WHERE _id=?", new String[]{Long.toString(id)})) {
            if (c.moveToFirst()) {
                return readTx(c);
            }
        }
        return null;
    }

    private static Tx readTx(Cursor c) {
        Tx t = new Tx();
        t.id = c.getLong(0);
        t.type = c.getString(1);
        t.amount = c.getLong(2);
        t.poolId = c.getLong(3);
        t.dstPoolId = c.getLong(4);
        t.categoryId = c.getLong(5);
        t.note = c.getString(6) == null ? "" : c.getString(6);
        t.ts = c.getLong(7);
        t.monthKey = c.getString(8);
        t.parentId = c.getLong(9);
        return t;
    }

    /**
     * @param filter all, expense, income, saving, cash or transfer
     */
    public List<Tx> entries(String filter, long poolId, String monthKey, int limit) {
        return entries(filter, poolId, monthKey, limit, null);
    }

    public List<Tx> entries(String filter, long poolId, String monthKey, int limit, String query) {
        List<Tx> out = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT _id, type, amount, pool_id, dst_pool_id, category_id, note, ts, month_key, parent_id"
                        + " FROM entries WHERE 1=1");
        List<String> args = new ArrayList<>();
        if ("cash".equals(filter)) {
            // Cash children are visible here; every other filter hides them.
            sql.append(" AND (type='cash_in' OR type='cash_out')");
        } else {
            sql.append(" AND parent_id=0");
            if ("expense".equals(filter)) {
                sql.append(" AND (type='expense' OR type='saving')");
            } else if ("income".equals(filter)) {
                sql.append(" AND type='income'");
            } else if ("saving".equals(filter)) {
                sql.append(" AND type='saving'");
            } else if ("transfer".equals(filter)) {
                sql.append(" AND type='transfer'");
            }
        }
        if (poolId > 0) {
            sql.append(" AND (pool_id=? OR dst_pool_id=?)");
            args.add(Long.toString(poolId));
            args.add(Long.toString(poolId));
        }
        if (monthKey != null && !monthKey.isEmpty()) {
            sql.append(" AND month_key=?");
            args.add(monthKey);
        }
        if (query != null && !query.trim().isEmpty()) {
            String like = "%" + query.trim() + "%";
            sql.append(" AND (IFNULL(note,'') LIKE ? OR CAST(amount AS TEXT) LIKE ?")
                    .append(" OR pool_id IN (SELECT _id FROM pools WHERE name LIKE ?)")
                    .append(" OR category_id IN (SELECT _id FROM categories")
                    .append(" WHERE name_de LIKE ? OR name_en LIKE ?)");
            for (int i = 0; i < 5; i++) {
                args.add(like);
            }
            Long parsed = null;
            try {
                parsed = Money.parse(query.trim());
            } catch (Exception ignored) {
                // Free-text searches such as a category name are not amounts.
            }
            if (parsed != null) {
                // Search uses the same parser as the amount fields (1.234, 12,50).
                sql.append(" OR amount = ?");
                args.add(Long.toString(parsed));
            }
            sql.append(")");
        }
        sql.append(" ORDER BY ts DESC, _id DESC");
        if (limit > 0) {
            sql.append(" LIMIT ").append(limit);
        }
        try (Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                out.add(readTx(c));
            }
        }
        return out;
    }

    public long cashBalance() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT SUM(CASE WHEN type='cash_in' THEN amount WHEN type='cash_out' THEN -amount ELSE 0 END)"
                        + " FROM entries", null)) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        return 0;
    }

    /** Expenses booked without a pool, i.e. straight from the free money. */
    public long directExpenses(String monthKey) {
        String sql = "SELECT SUM(amount) FROM entries WHERE type='expense' AND pool_id=0";
        String[] args = null;
        if (monthKey != null && !monthKey.isEmpty()) {
            sql += " AND month_key=?";
            args = new String[]{monthKey};
        }
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        return 0;
    }

    public long sumFor(String type, String monthKey) {
        String sql = "SELECT SUM(amount) FROM entries WHERE type=?";
        String[] args;
        if (monthKey != null && !monthKey.isEmpty()) {
            sql += " AND month_key=?";
            args = new String[]{type, monthKey};
        } else {
            args = new String[]{type};
        }
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        return 0;
    }

    /**
     * Total income for a financial month: sums all booked income entries and adds the
     * planned fixed income if it has not been auto-booked for the current month yet.
     */
    public long monthIncome(Context context, String monthKey) {
        long booked = sumFor("income", monthKey);
        long planned = Prefs.incomeAmount(context);
        if (planned <= 0 || !"fixed".equals(Prefs.incomeMode(context))) {
            return booked;
        }
        if (monthKey == null || !monthKey.equals(MonthEngine.currentKey(context))) {
            return booked;
        }
        if (monthKey.equals(Prefs.incomeBookedMonth(context))) {
            return booked;
        }
        // Backfill the marker for updates from 2.1.0, where the generated income
        // entry was identified by its note instead of a dedicated setting.
        String[] autoNotes = autoIncomeNotes(context);
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM entries WHERE type='income' AND month_key=?"
                        + " AND note IN (?,?,?) LIMIT 1",
                new String[]{monthKey, autoNotes[0], autoNotes[1], autoNotes[2]})) {
            if (c.moveToFirst()) {
                Prefs.setIncomeBookedMonth(context, monthKey);
                return booked;
            }
        }
        return booked + planned;
    }

    /** The generated-income note in every supported language, for 2.1.x backfill. */
    private static String[] autoIncomeNotes(Context context) {
        Locale[] locales = {Locale.GERMAN, Locale.ENGLISH, new Locale("pl")};
        String[] notes = new String[locales.length];
        Configuration base = new Configuration(context.getResources().getConfiguration());
        for (int i = 0; i < locales.length; i++) {
            Configuration config = new Configuration(base);
            config.setLocale(locales[i]);
            Context localized = context.createConfigurationContext(config);
            notes[i] = localized.getString(R.string.auto_income_note);
        }
        return notes;
    }

    /** Expenses per pool for one financial month, largest first. */
    public java.util.LinkedHashMap<Long, Long> expensesByPool(String monthKey) {
        java.util.LinkedHashMap<Long, Long> out = new java.util.LinkedHashMap<>();
        boolean hasMonth = monthKey != null && !monthKey.isEmpty();
        String sql = "SELECT pool_id, SUM(amount) FROM entries WHERE type='expense'"
                + (hasMonth ? " AND month_key=?" : "") + " GROUP BY pool_id ORDER BY SUM(amount) DESC";
        try (Cursor c = getReadableDatabase().rawQuery(sql,
                hasMonth ? new String[]{monthKey} : null)) {
            while (c.moveToNext()) {
                out.put(c.getLong(0), c.getLong(1));
            }
        }
        return out;
    }

    /** All saving entries for one pool, across all months. */
    public long savedForPool(long poolId) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT SUM(amount) FROM entries WHERE type='saving' AND pool_id=?",
                new String[]{Long.toString(poolId)})) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        return 0;
    }

    public long savedSum(String monthKey) {
        String sql = "SELECT SUM(amount) FROM entries WHERE type='saving'";
        String[] args = null;
        if (monthKey != null && !monthKey.isEmpty()) {
            sql += " AND month_key=?";
            args = new String[]{monthKey};
        }
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        return 0;
    }

    // ------------------------------------------------------------- fixed costs

    public List<FixedCost> fixedCosts() {
        List<FixedCost> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id, name, amount, pool_id, auto, paid_month, paid_entry_id"
                        + " FROM fixed_costs ORDER BY _id", null)) {
            while (c.moveToNext()) {
                FixedCost f = new FixedCost();
                f.id = c.getLong(0);
                f.name = c.getString(1);
                f.amount = c.getLong(2);
                f.poolId = c.getLong(3);
                f.auto = c.getInt(4);
                f.paidMonth = c.getString(5) == null ? "" : c.getString(5);
                f.paidEntryId = c.getLong(6);
                out.add(f);
            }
        }
        return out;
    }

    public long insertFixed(FixedCost f) {
        ContentValues v = fixedValues(f);
        return getWritableDatabase().insert("fixed_costs", null, v);
    }

    public void updateFixed(FixedCost f) {
        ContentValues v = fixedValues(f);
        getWritableDatabase().update("fixed_costs", v, "_id=?", new String[]{Long.toString(f.id)});
    }

    private ContentValues fixedValues(FixedCost f) {
        ContentValues v = new ContentValues();
        v.put("name", f.name);
        v.put("amount", f.amount);
        v.put("pool_id", f.poolId);
        v.put("auto", f.auto);
        v.put("paid_month", f.paidMonth);
        v.put("paid_entry_id", f.paidEntryId);
        return v;
    }

    public void deleteFixed(long id) {
        getWritableDatabase().delete("fixed_costs", "_id=?", new String[]{Long.toString(id)});
    }

    public void markFixedPaid(long id, String monthKey, long entryId) {
        ContentValues v = new ContentValues();
        v.put("paid_month", monthKey);
        v.put("paid_entry_id", entryId);
        getWritableDatabase().update("fixed_costs", v, "_id=?", new String[]{Long.toString(id)});
    }

    public void clearFixedPaid(long id) {
        ContentValues v = new ContentValues();
        v.put("paid_month", "");
        v.put("paid_entry_id", 0);
        getWritableDatabase().update("fixed_costs", v, "_id=?", new String[]{Long.toString(id)});
    }

    public void clearPaidMonths() {
        // Also drop the link; the old ledger entry stays as history.
        getWritableDatabase().execSQL("UPDATE fixed_costs SET paid_month='', paid_entry_id=0");
    }

    /** The fixed cost that generated this expense, or null for a normal entry. */
    public FixedCost fixedForEntry(long entryId) {
        if (entryId <= 0) {
            return null;
        }
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id, name, amount, pool_id, auto, paid_month, paid_entry_id"
                        + " FROM fixed_costs WHERE paid_entry_id=? LIMIT 1",
                new String[]{Long.toString(entryId)})) {
            if (!c.moveToFirst()) {
                return null;
            }
            FixedCost f = new FixedCost();
            f.id = c.getLong(0);
            f.name = c.getString(1);
            f.amount = c.getLong(2);
            f.poolId = c.getLong(3);
            f.auto = c.getInt(4);
            f.paidMonth = c.getString(5) == null ? "" : c.getString(5);
            f.paidEntryId = c.getLong(6);
            return f;
        }
    }

    // -------------------------------------------------------------- categories

    public List<Category> categories(boolean includeHidden) {
        return categories(null, includeHidden);
    }

    public List<Category> categories(String kind, boolean includeHidden) {
        List<Category> out = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT _id, name_de, name_en, preset_key, kind, hidden, pos FROM categories WHERE 1=1");
        List<String> args = new ArrayList<>();
        if (kind != null) {
            sql.append(" AND kind=?");
            args.add(kind);
        }
        if (!includeHidden) {
            sql.append(" AND hidden=0");
        }
        sql.append(" ORDER BY pos, _id");
        try (Cursor c = getReadableDatabase().rawQuery(sql.toString(),
                args.isEmpty() ? null : args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                Category cat = new Category();
                cat.id = c.getLong(0);
                cat.nameDe = c.getString(1);
                cat.nameEn = c.getString(2);
                cat.presetKey = c.getString(3);
                cat.kind = c.getString(4) == null ? "expense" : c.getString(4);
                cat.hidden = c.getInt(5) == 1;
                cat.pos = c.getInt(6);
                out.add(cat);
            }
        }
        return out;
    }

    public long categoryIdByPreset(String key) {
        if (key == null || key.isEmpty()) {
            return 0;
        }
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id FROM categories WHERE preset_key=? LIMIT 1",
                new String[]{key})) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        return 0;
    }

    public Category category(long id) {
        for (Category c : categories(true)) {
            if (c.id == id) {
                return c;
            }
        }
        return null;
    }

    public long insertCategory(Category cat) {
        ContentValues v = new ContentValues();
        v.put("name_de", cat.nameDe);
        v.put("name_en", cat.nameEn);
        v.put("preset_key", cat.presetKey);
        v.put("kind", cat.kind == null ? "expense" : cat.kind);
        v.put("hidden", cat.hidden ? 1 : 0);
        v.put("pos", 100 + count("categories"));
        return getWritableDatabase().insert("categories", null, v);
    }

    public void updateCategory(Category cat) {
        ContentValues v = new ContentValues();
        v.put("name_de", cat.nameDe);
        v.put("name_en", cat.nameEn);
        v.put("kind", cat.kind == null ? "expense" : cat.kind);
        v.put("hidden", cat.hidden ? 1 : 0);
        getWritableDatabase().update("categories", v, "_id=?", new String[]{Long.toString(cat.id)});
    }

    public void deleteCategory(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("category_id", 0);
            db.update("entries", v, "category_id=?", new String[]{Long.toString(id)});
            // Pools may use the category as their default; do not leave a
            // dangling reference that would make the pool unopenable.
            db.update("pools", v, "category_id=?", new String[]{Long.toString(id)});
            db.delete("categories", "_id=?", new String[]{Long.toString(id)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ------------------------------------------------------------- maintenance

    private int count(String table) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + table, null)) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    public void resetFinancialData() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("entries", null, null);
            db.delete("pools", null, null);
            db.delete("fixed_costs", null, null);
            db.delete("categories", "preset_key IS NULL", null);
            db.execSQL("UPDATE categories SET hidden=0");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Prefs.setLastMonth(ctx, "");
        Prefs.setIncomeBookedMonth(ctx, "");
    }

    public int poolCount() {
        return count("pools");
    }

    // ------------------------------------------------------- restore helpers

    public void clearForRestore() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("entries", null, null);
            db.delete("pools", null, null);
            db.delete("fixed_costs", null, null);
            db.delete("categories", null, null);
            db.delete("settings", null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void restorePool(Pool p) {
        ContentValues v = poolValues(p);
        v.put("_id", p.id);
        v.put("pos", p.pos);
        getWritableDatabase().insert("pools", null, v);
    }

    public void restoreCategory(Category cat) {
        ContentValues v = new ContentValues();
        v.put("_id", cat.id);
        v.put("name_de", cat.nameDe);
        v.put("name_en", cat.nameEn);
        v.put("preset_key", cat.presetKey);
        v.put("hidden", cat.hidden ? 1 : 0);
        v.put("pos", cat.pos);
        getWritableDatabase().insert("categories", null, v);
    }

    public void restoreFixed(FixedCost f) {
        ContentValues v = fixedValues(f);
        v.put("_id", f.id);
        getWritableDatabase().insert("fixed_costs", null, v);
    }

    public void restoreEntry(Tx t) {
        ContentValues v = new ContentValues();
        v.put("_id", t.id);
        v.put("type", t.type);
        v.put("amount", t.amount);
        v.put("pool_id", t.poolId);
        v.put("dst_pool_id", t.dstPoolId);
        v.put("category_id", t.categoryId);
        v.put("note", t.note);
        v.put("ts", t.ts);
        v.put("month_key", t.monthKey);
        getWritableDatabase().insert("entries", null, v);
    }

    public void seedPresetsIfMissing() {
        SQLiteDatabase db = getWritableDatabase();
        for (Category c : categories(true)) {
            if (c.presetKey != null) {
                return;
            }
        }
        seedCategories(db);
    }
}
