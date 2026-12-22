package local.mc;

import org.json.JSONObject;
import java.net.URLEncoder;
import java.util.Locale;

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
            new Profile(new String[]{"SET_QOS_SETTINGS", "SET_QOS", "QOS_SET", "SET_QOS_SETTING", "SET_QOS_CONF"}, "qos_switch", "qos_total_down_bw", "qos_total_up_bw", true),
            new Profile(new String[]{"SET_QOS", "QOS_SET", "SET_QOS_SETTINGS", "SET_QOS_SETTING"}, "qos_switch", "qos_down_bw", "qos_up_bw", true),
            new Profile(new String[]{"SET_SPEED_LIMIT", "SPEED_LIMIT_SET"}, "limit_speed_enable", "limit_down_speed", "limit_up_speed", false)
    };

    static final String PROBE_KEYS =
            "rate_limit_enable,down_rate_limit,up_rate_limit,"
            + "bandwidth_limit_enable,bandwidth_limit_down,bandwidth_limit_up,"
            + "qos_switch,qos_total_down_bw,qos_total_up_bw,qos_down_bw,qos_up_bw,"
            + "limit_speed_enable,limit_down_speed,limit_up_speed";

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

    static State read(Router r) {
        String menuNote = LimitMenu.read(r);
        try {
            JSONObject j = r.settings(PROBE_KEYS);
            return parse(j, menuNote);
        } catch (Exception e) {
            return new State(false, false, 0, false, null, menuNote);
        }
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
            JSONObject j = r.settings(PROBE_KEYS + ",wa_inner_version,cr_version,RD");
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
