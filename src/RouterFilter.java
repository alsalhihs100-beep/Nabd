package local.mc;

import org.json.JSONObject;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RouterFilter {
    static final String[] PROBE_BATCHES = {
            "url_filter_enable,url_filter_mode,url_filter_list,url_filter_rules,domain_filter_enable,domain_filter_list",
            "parental_control_enable,parental_url_list,firewall_enable,ip_port_filter_enable,mac_filter_enable,mac_filter_mode"
    };

    static final class State {
        final boolean supported;
        final boolean enabled;
        final String enableKey;
        final String listKey;
        final String modeKey;
        final String currentList;
        final String note;

        State(boolean supported, boolean enabled, String enableKey, String listKey, String modeKey, String currentList, String note) {
            this.supported = supported;
            this.enabled = enabled;
            this.enableKey = enableKey;
            this.listKey = listKey;
            this.modeKey = modeKey;
            this.currentList = currentList;
            this.note = note;
        }
    }

    static boolean nonEmpty(JSONObject j, String key) {
        return j != null && j.has(key) && !j.isNull(key) && !j.optString(key, "").trim().isEmpty();
    }

    static State parse(JSONObject j, String note) {
        if (nonEmpty(j, "url_filter_enable")) {
            String v = j.optString("url_filter_enable", "").trim();
            boolean en = "1".equals(v) || "true".equalsIgnoreCase(v) || "on".equalsIgnoreCase(v);
            String listKey = nonEmpty(j, "url_filter_list") ? "url_filter_list" : "url_filter_rules";
            String list = j.optString(listKey, "").trim();
            return new State(true, en, "url_filter_enable", listKey, "url_filter_mode", list, note);
        }
        if (nonEmpty(j, "domain_filter_enable")) {
            String v = j.optString("domain_filter_enable", "").trim();
            boolean en = "1".equals(v) || "true".equalsIgnoreCase(v) || "on".equalsIgnoreCase(v);
            String list = j.optString("domain_filter_list", "").trim();
            return new State(true, en, "domain_filter_enable", "domain_filter_list", "", list, note);
        }
        return new State(false, false, "", "", "", "", note);
    }

    static String scanUi() {
        LinkedHashSet<String> hits = new LinkedHashSet<>();
        Pattern p = Pattern.compile("(?i)\\b([a-z0-9_]*(?:url_?filter|domain_?filter|parental|mac_?filter|ip_?port_?filter)[a-z0-9_]*)\\b");
        for (String path : new String[]{"js/service.js", "js/config/menu.js"}) {
            try {
                String js = LimitMenu.load(path);
                if (js == null || js.isEmpty()) continue;
                Matcher m = p.matcher(js);
                while (m.find() && hits.size() < 6) hits.add(m.group(1));
            } catch (Exception ignored) {
            }
        }
        if (hits.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (String h : hits) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(h);
        }
        return sb.toString();
    }

    static State read(Router r) {
        JSONObject merged = new JSONObject();
        for (String batch : PROBE_BATCHES) {
            try {
                JSONObject part = r.settings(batch);
                for (Iterator<String> it = part.keys(); it.hasNext(); ) {
                    String k = it.next();
                    merged.put(k, part.optString(k, ""));
                }
            } catch (Exception ignored) {
            }
        }
        State s = parse(merged, "");
        if (s.supported) return s;

        ArrayList<String> active = new ArrayList<>();
        for (Iterator<String> it = merged.keys(); it.hasNext(); ) {
            String k = it.next();
            String v = merged.optString(k, "").trim();
            if (!v.isEmpty() && !"null".equalsIgnoreCase(v)) active.add(k + "=" + v);
        }
        String ui = scanUi();
        StringBuilder note = new StringBuilder("لا يدعم سوفتوير هذا الراوتر حجب المواقع/التطبيقات عبر URL Filter لجميع الأجهزة.");
        if (!active.isEmpty()) {
            note.append("\nمفاتيح نشطة: ");
            for (int i = 0; i < active.size(); i++) {
                if (i > 0) note.append("، ");
                note.append(active.get(i));
            }
        }
        if (!ui.isEmpty()) note.append("\nإشارات الواجهة: ").append(ui);
        return new State(false, false, "", "", "", "", note.toString());
    }

    static String applyDomains(Router r, State before, boolean enable, String domains) throws Exception {
        if (before == null || !before.supported) return "الراوتر لا يدعم الحجب الشبكي.";
        String[] ids = "url_filter_enable".equals(before.enableKey)
                ? new String[]{"URL_FILTER_SET", "SET_URL_FILTER", "SET_URL_FILTER_RULES"}
                : new String[]{"SET_DOMAIN_FILTER", "DOMAIN_FILTER_SET"};
        String lastRes = "";
        String lastId = ids[0];
        for (String id : ids) {
            JSONObject j = r.settings("wa_inner_version,cr_version,RD");
            String v = j.optString("wa_inner_version", "");
            String c = j.optString("cr_version", "");
            String rd = j.optString("RD", "");
            if (v.isEmpty() || rd.isEmpty()) return "تعذّر توثيق الطلب مع الراوتر.";
            String ad = Bands.md(Bands.md(v + c) + rd);
            StringBuilder form = new StringBuilder();
            form.append("isTest=false&goformId=").append(URLEncoder.encode(id, "UTF-8"));
            form.append("&").append(before.enableKey).append("=").append(enable ? "1" : "0");
            if (!before.modeKey.isEmpty()) form.append("&").append(before.modeKey).append("=1");
            if (enable) form.append("&").append(before.listKey).append("=").append(URLEncoder.encode(domains, "UTF-8"));
            form.append("&AD=").append(ad);
            JSONObject ans = r.request("set", form.toString());
            lastId = id;
            lastRes = ans.optString("result", "");
            if ("success".equalsIgnoreCase(lastRes) || "0".equals(lastRes)) {
                return enable ? "تم تفعيل الحجب على كل الشبكة" : "تم إلغاء الحجب الشبكي";
            }
        }
        return "رفض الراوتر الحجب الشبكي (" + lastId + ": " + (lastRes.isEmpty() ? "—" : lastRes) + ")";
    }
}
