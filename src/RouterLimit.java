package local.mc;

import org.json.JSONObject;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RouterLimit {
    static final class Profile {
        final String[] goformIds;
        final String enableKey;
        final String downKey;
        final String upKey;
        final boolean kbps;

        Profile(String[] goformIds, String enableKey, String downKey, String upKey, boolean kbps) {
            this.goformIds = goformIds;
            this.enableKey = enableKey;
            this.downKey = downKey;
            this.upKey = upKey;
            this.kbps = kbps;
        }
    }

    static final Profile[] PROFILES = {
            new Profile(new String[]{"SET_RATE_LIMIT", "RATE_LIMIT_SET", "SET_TRAFFIC_LIMIT", "RATE_LIMIT"}, "rate_limit_enable", "down_rate_limit", "up_rate_limit", true),
            new Profile(new String[]{"SET_BANDWIDTH_LIMIT", "BANDWIDTH_LIMIT_SET"}, "bandwidth_limit_enable", "bandwidth_limit_down", "bandwidth_limit_up", true),
            new Profile(new String[]{"SET_BANDWIDTH_LIMIT", "SET_RATE_LIMIT"}, "bw_limit_enable", "bw_down_limit", "bw_up_limit", true),
            new Profile(new String[]{"SET_SPEED_LIMIT", "SPEED_LIMIT_SET"}, "speed_limit_enable", "down_speed_limit", "up_speed_limit", true),
            new Profile(new String[]{"SET_SPEED_LIMIT", "SPEED_LIMIT_SET"}, "limit_speed_enable", "limit_down_speed", "limit_up_speed", false),
            new Profile(new String[]{"SET_QOS_SETTINGS", "SET_QOS", "QOS_SET", "SET_QOS_SETTING", "SET_QOS_CONF"}, "qos_switch", "qos_total_down_bw", "qos_total_up_bw", true),
            new Profile(new String[]{"SET_QOS", "QOS_SET", "SET_QOS_SETTINGS", "SET_QOS_SETTING"}, "qos_switch", "qos_down_bw", "qos_up_bw", true),
            new Profile(new String[]{"SET_QOS", "QOS_SET", "SET_QOS_SETTINGS"}, "qos_switch", "qos_down_rate", "qos_up_rate", true),
            new Profile(new String[]{"SET_QOS", "QOS_SET", "SET_QOS_SETTINGS"}, "qos_enable", "qos_down_bw", "qos_up_bw", true),
            new Profile(new String[]{"SET_QOS", "QOS_SET", "SET_QOS_SETTINGS"}, "qos_enable", "qos_down_rate", "qos_up_rate", true),
            new Profile(new String[]{"SET_QOS", "QOS_SET", "SET_QOS_SETTINGS"}, "qos_enable", "qos_max_down", "qos_max_up", true),
            new Profile(new String[]{"SET_TRAFFIC_CONTROL", "SET_TC_CONFIG", "SET_QOS"}, "tc_enable", "tc_down_bw", "tc_up_bw", true),
            new Profile(new String[]{"SET_TRAFFIC_CONTROL", "SET_RATE_LIMIT"}, "traffic_control_enable", "down_rate_limit", "up_rate_limit", true)
    };

    static final String[] PROBE_BATCHES = {
            "rate_limit_enable,down_rate_limit,up_rate_limit,bandwidth_limit_enable,bandwidth_limit_down,bandwidth_limit_up,bw_limit_enable,bw_down_limit,bw_up_limit,limit_speed_enable,limit_down_speed,limit_up_speed,speed_limit_enable,down_speed_limit,up_speed_limit",
            "qos_switch,qos_enable,qos_mode,qos_type,qos_total_down_bw,qos_total_up_bw,qos_down_bw,qos_up_bw,qos_max_down,qos_max_up,qos_down_rate,qos_up_rate,qos_download,qos_upload,qos_rule,qos_list",
            "tc_enable,tc_down_bw,tc_up_bw,traffic_control_enable,traffic_shaping_enable,max_down_bw,max_up_bw,wan_down_bw,wan_up_bw,lan_qos_enable,guest_wifi_rate_limit,wa_inner_version,cr_version"
    };

    static final String PROBE_KEYS = PROBE_BATCHES[0] + "," + PROBE_BATCHES[1] + "," + PROBE_BATCHES[2];

    static final class State {
        final boolean supported;
        final boolean enabled;
        final int mbps;
        final boolean hasUp;
        final Profile profile;
        final String menuNote;

        State(boolean supported, boolean enabled, int mbps, boolean hasUp, Profile profile, String menuNote) {
            this.supported = supported;
            this.enabled = enabled;
            this.mbps = mbps;
            this.hasUp = hasUp;
            this.profile = profile;
            this.menuNote = menuNote;
        }

        String summary() {
            if (!supported) return menuNote;
            if (!enabled) return "الراوتر يدعم تحديد السرعة (" + profile.enableKey + ") • الحدّ غير مفعّل حاليًا";
            return mbps > 0
                    ? "الحدّ مفعّل على الراوتر: " + mbps + " Mbps لجميع الأجهزة"
                    : "الحدّ مفعّل على الراوتر لجميع الأجهزة";
        }
    }

    static Profile detectProfile(JSONObject j) {
        if (j == null) return null;
        for (Profile p : PROFILES) {
            if (hasField(j, p.enableKey) && hasField(j, p.downKey)) {
                return p;
            }
        }
        return null;
    }

    private static boolean hasField(JSONObject j, String key) {
        return j.has(key) && !j.isNull(key) && !j.optString(key, "").trim().isEmpty();
    }

    static State parse(JSONObject j, String menuNote) {
        Profile p = detectProfile(j);
        if (p == null) {
            return new State(false, false, 0, false, null, menuNote);
        }
        String enRaw = j.optString(p.enableKey, "").trim();
        boolean enabled = "1".equals(enRaw) || "true".equalsIgnoreCase(enRaw) || "on".equalsIgnoreCase(enRaw);
        int mbps = parseMbps(j.optString(p.downKey, ""), p.kbps);
        boolean hasUp = p.upKey != null && !p.upKey.isEmpty() && hasField(j, p.upKey);
        return new State(true, enabled, mbps, hasUp, p, menuNote);
    }

    static int parseMbps(String raw, boolean kbps) {
        if (raw == null) return 0;
        String s = raw.trim();
        if (!s.matches("[0-9]{1,9}")) return 0;
        long val = Long.parseLong(s);
        if (val <= 0) return 0;
        if (!kbps) return (int) Math.min(1000, val);
        return (int) Math.max(1, Math.min(1000, Math.round(val / 1000.0)));
    }

    static String encodeRate(int mbps, boolean kbps) {
        int clamped = Math.max(1, Math.min(1000, mbps));
        return String.valueOf(kbps ? clamped * 1000 : clamped);
    }

    static String buildForm(Profile p, String goformId, boolean enable, int mbps, boolean includeUp, String ad) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("isTest=false&goformId=").append(URLEncoder.encode(goformId, "UTF-8"));
        sb.append("&").append(p.enableKey).append("=").append(enable ? "1" : "0");
        if (enable) {
            String rate = encodeRate(mbps, p.kbps);
            sb.append("&").append(p.downKey).append("=").append(rate);
            if (includeUp && p.upKey != null && !p.upKey.isEmpty()) {
                sb.append("&").append(p.upKey).append("=").append(rate);
            }
        }
        sb.append("&AD=").append(ad);
        return sb.toString();
    }

    static JSONObject probeAll(Router r) {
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
        return merged;
    }

    static String scanWebUiHits() {
        LinkedHashSet<String> hits = new LinkedHashSet<>();
        Pattern p = Pattern.compile("(?i)\\b([a-z0-9_]*(?:qos|rate_?limit|bandwidth_?limit|speed_?limit|traffic_?(?:control|shaping)|tc_enable)[a-z0-9_]*)\\b");
        for (String path : new String[]{"js/service.js", "js/config/menu.js"}) {
            try {
                String js = LimitMenu.load(path);
                if (js == null || js.isEmpty()) continue;
                Matcher m = p.matcher(js);
                while (m.find() && hits.size() < 6) {
                    hits.add(m.group(1));
                }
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

    static String buildDiagnosticNote(String menuNote, JSONObject j, String uiHits) {
        ArrayList<String> foundKeys = new ArrayList<>();
        if (j != null) {
            for (Iterator<String> it = j.keys(); it.hasNext(); ) {
                String k = it.next();
                if ("wa_inner_version".equals(k) || "cr_version".equals(k)) continue;
                String v = j.optString(k, "").trim();
                if (!v.isEmpty() && !"null".equalsIgnoreCase(v)) {
                    foundKeys.add(k + "=" + v);
                }
            }
        }
        String ver = j != null ? j.optString("wa_inner_version", "").trim() : "";
        StringBuilder sb = new StringBuilder(menuNote);
        if (!ver.isEmpty()) sb.append("\nالإصدار: ").append(ver);
        if (!foundKeys.isEmpty()) {
            sb.append("\nمفاتيح نشطة: ");
            for (int i = 0; i < foundKeys.size(); i++) {
                if (i > 0) sb.append("، ");
                sb.append(foundKeys.get(i));
            }
        } else {
            sb.append("\nفُحصت 40+ دالة ومفتاح تقييد ولم يرجع الراوتر أي قيمة.");
        }
        if (!uiHits.isEmpty()) {
            sb.append("\nإشارات في ملفات الواجهة: ").append(uiHits);
        }
        return sb.toString();
    }

    static State read(Router r) {
        String menuNote = LimitMenu.read(r);
        JSONObject j = probeAll(r);
        State s = parse(j, menuNote);
        if (s.supported) return s;
        String uiHits = scanWebUiHits();
        return new State(false, false, 0, false, null, buildDiagnosticNote(menuNote, j, uiHits));
    }

    static String apply(Router r, State before, boolean enable, int mbps) throws Exception {
        if (before == null || !before.supported || before.profile == null) {
            return "هذا الإصدار من الراوتر لا يدعم تحديد السرعة.";
        }
        Profile p = before.profile;
        String lastResult = "";
        String lastId = p.goformIds[0];
        boolean accepted = false;

        for (String id : p.goformIds) {
            JSONObject j = r.settings(p.enableKey + "," + p.downKey + (before.hasUp ? "," + p.upKey : "") + ",wa_inner_version,cr_version,RD");
            String v = j.optString("wa_inner_version", "");
            String c = j.optString("cr_version", "");
            String rd = j.optString("RD", "");
            if (v.isEmpty() || rd.isEmpty() || !j.has("cr_version") || j.isNull("RD") || j.isNull("wa_inner_version")) {
                return "الراوتر لم يؤكد دعم التعديل. لم يُرسل تغيير.";
            }
            String ad = Bands.md(Bands.md(v + c) + rd);
            String form = buildForm(p, id, enable, mbps, before.hasUp, ad);
            JSONObject answer = r.request("set", form);
            String result = answer.optString("result", "");
            lastId = id;
            lastResult = result;
            if ("success".equalsIgnoreCase(result) || "0".equals(result)) {
                accepted = true;
                break;
            }
        }

        if (!accepted) {
            return "رفض الراوتر طلب تحديد السرعة (" + lastId + ": " + (lastResult.isEmpty() ? "—" : lastResult) + ").\nقد يكون التعديل غير متاح في سوفتوير هذا الإصدار.";
        }
        Thread.sleep(900);
        State after = read(r);
        if (!after.supported) {
            return "أُرسل الطلب للراوتر لكن تعذّر تأكيد الحالة الجديدة.";
        }
        if (after.enabled != enable) {
            return "استلم الراوتر الطلب (" + lastId + ") لكن لم تتغيّر حالة التقييد.";
        }
        return enable
                ? String.format(Locale.US, "تم تفعيل تحديد السرعة على الراوتر: %d Mbps لجميع الأجهزة", Math.max(1, Math.min(1000, mbps)))
                : "تم إلغاء تحديد السرعة على الراوتر";
    }
}
