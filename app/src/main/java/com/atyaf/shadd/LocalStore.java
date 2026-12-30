package com.atyaf.shadd;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class LocalStore {
    private static final String PREFS_NAME = "atyaf_shadd_v11_prefs";
    public static final int MAX_ACCOUNTS = 200;

    public static final int FIXED_API_ID = 2040;
    public static final String FIXED_API_HASH = "b18441a1ff607e10a989891a5462e627";

    public static final String DEV_1_URL = "https://t.me/yokairos";
    public static final String DEV_2_URL = "https://t.me/nq6q6";

    private final SharedPreferences prefs;

    public LocalStore(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static class TelegramAccount {
        public String id;
        public String phone; // e.g. 964000000000
        public String label;
        public String sessionString;
        public String authKeyHex;
        public int dcId;
        public boolean enabled;
        public boolean verified;
        public int sentCount;
        public long addedAt;

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("phone", phone);
            o.put("label", label);
            o.put("sessionString", sessionString);
            o.put("authKeyHex", authKeyHex);
            o.put("dcId", dcId);
            o.put("enabled", enabled);
            o.put("verified", verified);
            o.put("sentCount", sentCount);
            o.put("addedAt", addedAt);
            return o;
        }

        public static TelegramAccount fromJson(JSONObject o) {
            TelegramAccount a = new TelegramAccount();
            a.id = o.optString("id", "");
            a.phone = o.optString("phone", "");
            a.label = o.optString("label", a.phone);
            a.sessionString = o.optString("sessionString", "");
            a.authKeyHex = o.optString("authKeyHex", "");
            a.dcId = o.optInt("dcId", 2);
            a.enabled = o.optBoolean("enabled", true);
            a.verified = o.optBoolean("verified", false);
            a.sentCount = o.optInt("sentCount", 0);
            a.addedAt = o.optLong("addedAt", 0L);
            return a;
        }
    }

    public static String normalizePhone(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("[^0-9]", "");
    }

    public String getLinks() { return prefs.getString("links", ""); }
    public void setLinks(String v) { prefs.edit().putString("links", v == null ? "" : v.trim()).apply(); }

    public String getViolation() { return prefs.getString("violation", ""); }
    public void setViolation(String v) { prefs.edit().putString("violation", v == null ? "" : v.trim()).apply(); }

    public String getReason() { return prefs.getString("reason", ""); }
    public void setReason(String v) { prefs.edit().putString("reason", v == null ? "" : v.trim()).apply(); }

    public String getCount() { return prefs.getString("count", ""); }
    public void setCount(String v) { prefs.edit().putString("count", v == null ? "" : v.trim()).apply(); }

    public String getDelay() { return prefs.getString("delay", ""); }
    public void setDelay(String v) { prefs.edit().putString("delay", v == null ? "" : v.trim()).apply(); }

    public int getTotalReports() { return prefs.getInt("total_reports", 0); }
    public void addTotalReports(int n) { prefs.edit().putInt("total_reports", getTotalReports() + Math.max(0, n)).apply(); }

    public List<TelegramAccount> getAccounts() {
        List<TelegramAccount> list = new ArrayList<>();
        String raw = prefs.getString("accounts_json", "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                list.add(TelegramAccount.fromJson(arr.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    public List<TelegramAccount> getEnabledAccounts() {
        List<TelegramAccount> out = new ArrayList<>();
        for (TelegramAccount a : getAccounts()) {
            if (a.enabled && a.verified) out.add(a);
        }
        return out;
    }

    public void saveAccounts(List<TelegramAccount> accounts) {
        JSONArray arr = new JSONArray();
        for (TelegramAccount a : accounts) {
            try {
                arr.put(a.toJson());
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString("accounts_json", arr.toString()).apply();
    }

    public void upsertAccount(TelegramAccount acc) {
        List<TelegramAccount> list = getAccounts();
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).phone.equals(acc.phone) || list.get(i).id.equals(acc.id)) {
                list.set(i, acc);
                replaced = true;
                break;
            }
        }
        if (!replaced && list.size() < MAX_ACCOUNTS) {
            list.add(acc);
        }
        saveAccounts(list);
    }

    public void toggleAccountEnabled(String phone) {
        List<TelegramAccount> list = getAccounts();
        for (TelegramAccount a : list) {
            if (a.phone.equals(phone)) {
                a.enabled = !a.enabled;
                break;
            }
        }
        saveAccounts(list);
    }

    public void removeAccountByPhone(String phone) {
        List<TelegramAccount> list = getAccounts();
        List<TelegramAccount> filtered = new ArrayList<>();
        for (TelegramAccount a : list) {
            if (!a.phone.equals(phone)) filtered.add(a);
        }
        saveAccounts(filtered);
    }

    public void clearAllAccounts() {
        saveAccounts(new ArrayList<>());
    }

    public void incrementAccountSent(String phone, int delta) {
        List<TelegramAccount> list = getAccounts();
        for (TelegramAccount a : list) {
            if (a.phone.equals(phone)) {
                a.sentCount += delta;
                break;
            }
        }
        saveAccounts(list);
    }

    public int getAccountsCount() { return getAccounts().size(); }

    public int getEnabledAccountsCount() { return getEnabledAccounts().size(); }

    public String getAccountsSummary() {
        List<TelegramAccount> list = getAccounts();
        if (list.isEmpty()) return "لا توجد حسابات مضافة بعد (يدعم 50+ حساب).";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            TelegramAccount a = list.get(i);
            if (i > 0) sb.append("\n");
            sb.append(i + 1).append(". ").append(a.phone);
            sb.append(" [DC").append(a.dcId).append("]");
            sb.append(a.enabled ? " • نشط" : " • متوقف");
            sb.append(" (مرسل: ").append(a.sentCount).append(")");
        }
        return sb.toString();
    }

    public String getLogs() { return prefs.getString("logs", ""); }
    public void appendLog(String line) {
        String cur = getLogs();
        String updated = cur.isEmpty() ? line : line + "\n" + cur;
        prefs.edit().putString("logs", updated).apply();
    }
    public void clearLogs() { prefs.edit().putString("logs", "").apply(); }
}
