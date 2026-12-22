package local.mc;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class RouterLimitTest {
    @Test
    public void detectsSupportedProfiles() throws Exception {
        JSONObject empty = new JSONObject();
        RouterLimit.State unsupported = RouterLimit.parse(empty, "غير مدعوم");
        assertFalse(unsupported.supported);
        assertEquals("غير مدعوم", unsupported.summary());

        JSONObject blankKeys = new JSONObject()
                .put("rate_limit_enable", "")
                .put("down_rate_limit", "");
        assertFalse(RouterLimit.parse(blankKeys, "غير مدعوم").supported);

        JSONObject rate = new JSONObject()
                .put("rate_limit_enable", "1")
                .put("down_rate_limit", "20000")
                .put("up_rate_limit", "10000");
        RouterLimit.State s = RouterLimit.parse(rate, "");
        assertTrue(s.supported);
        assertTrue(s.enabled);
        assertTrue(s.hasUp);
        assertEquals(20, s.mbps);
        assertEquals("SET_RATE_LIMIT", s.profile.goformIds[0]);
    }

    @Test
    public void parsesQosProfileDisabledWithoutUpKey() throws Exception {
        JSONObject qos = new JSONObject()
                .put("qos_switch", "0")
                .put("qos_total_down_bw", "15000");
        RouterLimit.State s = RouterLimit.parse(qos, "");
        assertTrue(s.supported);
        assertFalse(s.enabled);
        assertFalse(s.hasUp);
        assertEquals(15, s.mbps);
        assertEquals("SET_QOS_SETTINGS", s.profile.goformIds[0]);
    }

    @Test
    public void buildsSignedFormCorrectly() throws Exception {
        RouterLimit.Profile p = RouterLimit.PROFILES[0];
        String formEnable = RouterLimit.buildForm(p, p.goformIds[0], true, 10, true, "deadbeef");
        assertTrue(formEnable.contains("goformId=SET_RATE_LIMIT"));
        assertTrue(formEnable.contains("rate_limit_enable=1"));
        assertTrue(formEnable.contains("down_rate_limit=10000"));
        assertTrue(formEnable.contains("up_rate_limit=10000"));
        assertTrue(formEnable.endsWith("&AD=deadbeef"));

        String formNoUp = RouterLimit.buildForm(p, p.goformIds[0], true, 10, false, "deadbeef");
        assertFalse(formNoUp.contains("up_rate_limit="));

        String formDisable = RouterLimit.buildForm(p, p.goformIds[0], false, 10, true, "deadbeef");
        assertTrue(formDisable.contains("rate_limit_enable=0"));
        assertFalse(formDisable.contains("down_rate_limit="));
    }

    @Test
    public void buildsDiagnosticNoteWithVersionAndKeys() throws Exception {
        JSONObject j = new JSONObject()
                .put("wa_inner_version", "BD_MC801AV1.0.0B01")
                .put("qos_mode", "priority")
                .put("rate_limit_enable", "");
        String note = RouterLimit.buildDiagnosticNote("لم يظهر خيار", j, "SET_QOS");
        assertTrue(note.contains("BD_MC801AV1.0.0B01"));
        assertTrue(note.contains("qos_mode=priority"));
        assertTrue(note.contains("SET_QOS"));
        assertFalse(note.contains("rate_limit_enable="));
    }
}
