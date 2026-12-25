package com.sdust.erke.miuix;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 实验性多账号支持。
 *
 * 思路：界面和现有代码仍然只读写 "erke" 这一个 prefs 文件，切换账号时先把当前账号的
 * 账号相关键快照到 "erke_acct_<id>"，再用目标账号的快照覆盖 "erke"。因此无需改动
 * Favorites / Notify / 各 Activity 的存储路径。
 *
 * 隔离范围："erke" 中除全局界面设置外的所有键，以及 "erke_messages" 消息历史。
 */
public final class Accounts {
    private static final String REG = "erke_accounts";
    private static final String K_IDS = "ids";
    private static final String K_CURRENT = "current";
    private static final String K_PRIMARY = "primary";
    private static final String LIVE = "erke";
    private static final String MSGS = "erke_messages";
    private static final String STASH_PREFIX = "erke_acct_";

    /** 设备级设置：切换账号时保留，不写入账号快照。 */
    private static final Set<String> GLOBAL = new HashSet<>(Arrays.asList(
            "theme_mode", "dark", "accent", "float_nav", "blur_bars", "glass_ui", "dev_options", "ui_style"
    ));

    private Accounts() {}

    private static SharedPreferences reg(Context c) {
        return c.getSharedPreferences(REG, Context.MODE_PRIVATE);
    }

    private static SharedPreferences live(Context c) {
        return c.getSharedPreferences(LIVE, Context.MODE_PRIVATE);
    }

    private static SharedPreferences msgs(Context c) {
        return c.getSharedPreferences(MSGS, Context.MODE_PRIVATE);
    }

    private static SharedPreferences stash(Context c, String id) {
        return c.getSharedPreferences(STASH_PREFIX + id, Context.MODE_PRIVATE);
    }

    /** 首次运行（或从单账号版本升级）时建立账号表，并保留现有数据。 */
    public static synchronized void ensureInit(Context c) {
        SharedPreferences r = reg(c);
        if (!r.getString(K_IDS, "").isEmpty()) return;
        String id = newId();
        r.edit().putString(K_IDS, toJson(Arrays.asList(id)).toString())
                .putString(K_CURRENT, id).apply();
        snapshot(c);
    }

    public static String currentId(Context c) {
        ensureInit(c);
        return reg(c).getString(K_CURRENT, "");
    }

    public static List<String> ids(Context c) {
        ensureInit(c);
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(reg(c).getString(K_IDS, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.optString(i));
        } catch (Exception ignored) {
        }
        return out;
    }

    public static String label(Context c, String id) {
        String u;
        if (id.equals(currentId(c))) {
            u = live(c).getString("user", "");
        } else {
            u = stash(c, id).getString("acct.user", "");
        }
        if (u == null || u.isEmpty()) return "未登录账号";
        return u;
    }

    public static boolean isDev(Context c) {
        return live(c).getBoolean("dev_options", false);
    }

    public static void setDev(Context c, boolean on) {
        live(c).edit().putBoolean("dev_options", on).apply();
    }

    public static String primaryId(Context c) {
        ensureInit(c);
        return reg(c).getString(K_PRIMARY, "");
    }

    public static synchronized void setPrimary(Context c, String id) {
        ensureInit(c);
        if (ids(c).contains(id)) reg(c).edit().putString(K_PRIMARY, id).apply();
    }

    /**
     * 冷启动规则：
     * 1. 只有单个账号时关闭开发者选项（多账号时保留）；
     * 2. 设置了主账号则自动切回主账号。
     */
    public static synchronized void applyStartupRules(Context c) {
        ensureInit(c);
        if (ids(c).size() <= 1 && DevScripts.count(c) == 0) setDev(c, false);
        String p = reg(c).getString(K_PRIMARY, "");
        if (!p.isEmpty() && ids(c).contains(p) && !p.equals(currentId(c))) {
            switchTo(c, p);
        }
    }

    /** 把 "erke" 的账号数据与 "erke_messages" 写入当前账号快照。 */
    public static synchronized void snapshot(Context c) {
        String id = reg(c).getString(K_CURRENT, "");
        if (id.isEmpty()) return;
        SharedPreferences.Editor e = stash(c, id).edit().clear();
        for (Map.Entry<String, ?> en : live(c).getAll().entrySet()) {
            if (GLOBAL.contains(en.getKey())) continue;
            put(e, "acct." + en.getKey(), en.getValue());
        }
        for (Map.Entry<String, ?> en : msgs(c).getAll().entrySet()) {
            put(e, "msg." + en.getKey(), en.getValue());
        }
        e.apply();
    }

    /** 保存当前账号后，把目标账号的数据载入 "erke"。 */
    public static synchronized void switchTo(Context c, String id) {
        ensureInit(c);
        if (id.equals(reg(c).getString(K_CURRENT, ""))) return;
        snapshot(c);
        load(c, id);
    }

    /** 新建空账号并切换过去（当前账号先保存）。 */
    public static synchronized String addNew(Context c) {
        ensureInit(c);
        snapshot(c);
        String id = newId();
        List<String> all = ids(c);
        all.add(id);
        reg(c).edit().putString(K_IDS, toJson(all).toString()).putString(K_CURRENT, id).apply();
        clearLive(c);
        return id;
    }

    /** 删除账号；删除当前账号时切到剩余的第一个，全部删完则保留一个空账号。 */
    public static synchronized void remove(Context c, String id) {
        ensureInit(c);
        List<String> all = ids(c);
        all.remove(id);
        String cur = reg(c).getString(K_CURRENT, "");
        if (id.equals(reg(c).getString(K_PRIMARY, ""))) {
            reg(c).edit().remove(K_PRIMARY).apply();
        }
        if (all.isEmpty()) {
            String nid = newId();
            reg(c).edit().putString(K_IDS, toJson(Arrays.asList(nid)).toString())
                    .putString(K_CURRENT, nid).apply();
            clearLive(c);
            stash(c, id).edit().clear().apply();
            return;
        }
        reg(c).edit().putString(K_IDS, toJson(all).toString()).apply();
        stash(c, id).edit().clear().apply();
        if (id.equals(cur)) {
            reg(c).edit().putString(K_CURRENT, all.get(0)).apply();
            load(c, all.get(0));
        }
    }

    private static void load(Context c, String id) {
        clearLive(c);
        SharedPreferences s = stash(c, id);
        SharedPreferences.Editor le = live(c).edit();
        SharedPreferences.Editor me = msgs(c).edit();
        for (Map.Entry<String, ?> en : s.getAll().entrySet()) {
            String k = en.getKey();
            if (k.startsWith("acct.")) {
                put(le, k.substring(5), en.getValue());
            } else if (k.startsWith("msg.")) {
                put(me, k.substring(4), en.getValue());
            }
        }
        le.apply();
        me.apply();
        reg(c).edit().putString(K_CURRENT, id).apply();
    }

    private static void clearLive(Context c) {
        SharedPreferences.Editor le = live(c).edit();
        for (String k : live(c).getAll().keySet()) {
            if (!GLOBAL.contains(k)) le.remove(k);
        }
        le.apply();
        msgs(c).edit().clear().apply();
    }

    private static void put(SharedPreferences.Editor e, String k, Object v) {
        if (v instanceof String) e.putString(k, (String) v);
        else if (v instanceof Boolean) e.putBoolean(k, (Boolean) v);
        else if (v instanceof Integer) e.putInt(k, (Integer) v);
        else if (v instanceof Long) e.putLong(k, (Long) v);
        else if (v instanceof Float) e.putFloat(k, (Float) v);
    }

    private static JSONArray toJson(List<String> ids) {
        JSONArray a = new JSONArray();
        for (String s : ids) a.put(s);
        return a;
    }

    private static String newId() {
        return "a" + System.currentTimeMillis() + (int) (Math.random() * 1000);
    }
}
