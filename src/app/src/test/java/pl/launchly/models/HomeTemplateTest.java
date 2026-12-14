package pl.launchly.models;

import org.junit.Test;
import java.util.*;
import pl.launchly.configuration.ConfigCodec;
import static org.junit.Assert.*;
import static pl.launchly.models.HomeTemplate.Shortcut.*;

public class HomeTemplateTest {
    private final Config config = new Config();
    private final Map<HomeTemplate.Shortcut, String> roles = Map.of(
            PHONE, "app.phone", SMS, "app.sms", CAMERA, "app.photo", CALENDAR, "app.calendar");

    private List<String> visible(boolean dock) {
        List<String> order = new ArrayList<>();
        for (Config.App item : config.apps) {
            if (item.visible && item.dock == dock) order.add(item.id);
        }
        return order;
    }

    @Test public void easyViewUsesOnlyInstalledShortcutsAndKeepsUserData() {
        config.apps.add(new Config.App("app.custom", "Work", true));
        config.apps.add(new Config.App("app.phone", "Call", false));
        config.starts.add(new Config.Start("app.custom", 900, true));
        HomeTemplate.SENIOR.apply(config, roles);
        HomeTemplate.SENIOR.apply(config, roles);
        assertEquals(List.of("app.phone", "app.sms"), visible(true));
        assertEquals(List.of("app.photo", "app.calendar", "app.custom"), visible(false));
        assertEquals("Call", config.app("app.phone").alias);
        assertEquals(900, config.start("app.custom").delay);
        assertTrue(config.allowed("app.phone"));
        assertTrue(config.senior());
    }

    @Test public void switchingPresetsKeepsAllVisibleApps() {
        HomeTemplate.SENIOR.apply(config, roles);
        HomeTemplate.CLASSIC.apply(config, roles);
        assertFalse(config.senior());
        assertEquals(2, visible(true).size());
        HomeTemplate.COMPACT.apply(config, roles);
        assertTrue(visible(true).isEmpty());
        assertEquals(4, visible(false).size());
        assertEquals(5, config.columns);
    }

    @Test public void emptyDeviceDoesNotGetUnusableShortcuts() {
        HomeTemplate.SENIOR.apply(config, Collections.emptyMap());
        assertTrue(config.apps.isEmpty());
    }

    @Test public void changesOrderWithinBothAreasAndMovesBetweenThem() {
        HomeTemplate.SENIOR.apply(config, roles);
        assertTrue(config.move("app.phone", "app.sms", true));
        assertEquals(List.of("app.sms", "app.phone"), visible(true));
        assertTrue(config.move("app.calendar", "app.photo", false));
        assertEquals(List.of("app.calendar", "app.photo"), visible(false));
        assertTrue(config.move("app.calendar", "app.phone", true));
        assertEquals(List.of("app.sms", "app.calendar", "app.phone"), visible(true));
        assertTrue(config.move("app.calendar", null, false));
        assertEquals(List.of("app.photo", "app.calendar"), visible(false));
        assertEquals(4, config.apps.size());
    }

    @Test public void rejectsUnknownHiddenAndWrongSurfaceTargets() {
        HomeTemplate.SENIOR.apply(config, roles);
        config.apps.add(new Config.App("not.shown", "", false));
        assertFalse(config.move("unknown", null, true));
        assertFalse(config.move("not.shown", null, false));
        assertFalse(config.move("app.photo", "app.sms", false));
        assertFalse(config.move("app.sms", "not.shown", true));
        assertFalse(config.move("app.sms", "app.sms", true));
        assertEquals(List.of("app.phone", "app.sms"), visible(true));
    }

    @Test public void persistentSnapshotAndExportKeepDockAndTemplate() throws Exception {
        HomeTemplate.SENIOR.apply(config, roles);
        Config snapshot = config.copy();
        config.move("app.phone", null, false);
        ConfigCodec codec = new ConfigCodec();
        Config restored = codec.decode(codec.encode(snapshot, null), null);
        assertTrue(restored.senior());
        assertTrue(restored.app("app.phone").dock);
        assertFalse(config.app("app.phone").dock);
    }

    @Test public void existingConfigurationIsNeverSeededDuringImport() throws Exception {
        ConfigCodec codec = new ConfigCodec();
        Config existing = codec.decode("{\"version\":1,\"apps\":[{\"id\":\"my.tool\",\"visible\":true}]}", null);
        assertFalse(existing.senior());
        assertEquals(1, existing.apps.size());
        assertFalse(existing.app("my.tool").dock);
        assertTrue(existing.app("my.tool").visible);
        assertTrue(codec.decode("{\"version\":1}", null).apps.isEmpty());
    }

    @Test public void rejectsInvalidPresetsAndInconsistentEntries() {
        ConfigCodec codec = new ConfigCodec();
        assertThrows(IllegalArgumentException.class, () -> codec.decode(
                "{\"version\":2,\"template\":\"invalid\"}", null));
        assertThrows(IllegalArgumentException.class, () -> codec.decode(
                "{\"version\":2,\"apps\":[{\"id\":\"my.tool\",\"dock\":true,\"visible\":false}]}", null));
    }
}
