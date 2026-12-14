package pl.launchly.services;

import java.util.Queue;
import org.junit.Test;
import pl.launchly.models.Config;
import static org.junit.Assert.*;

public class StartPolicyTest {
    @Test public void onlyEnabledTriggersRun() {
        Config c = new Config();
        assertTrue(StartPolicy.shouldRun(c, true, false));
        assertFalse(StartPolicy.shouldRun(c, false, true));
        c.onFirst = true;
        assertTrue(StartPolicy.shouldRun(c, false, true));
        assertFalse(StartPolicy.shouldRun(c, false, false));
        c.onBoot = false;
        assertFalse(StartPolicy.shouldRun(c, true, false));
    }

    @Test public void bootAndFirstOpenRunOnlyOnceAcrossHomeEvents() {
        Config c = new Config();
        c.onFirst = true;
        StartPolicy policy = new StartPolicy();
        assertTrue(policy.consume(c, true, true));
        assertFalse(policy.consume(c, true, true));
        assertFalse(policy.consume(c, false, true));
    }

    @Test public void kioskAlwaysIncludesHomeAndSkipsInactiveEntries() {
        Config c = new Config();
        c.apps.add(new Config.App("visible", "", true));
        c.apps.add(new Config.App("hidden", "", false));
        c.starts.add(new Config.Start("automatic", 0, true));
        c.starts.add(new Config.Start("visible", 0, true));
        c.starts.add(new Config.Start("disabled", 0, false));
        assertEquals(java.util.Set.of("home", "visible", "automatic"), c.kioskPackages("home"));
    }

    @Test public void queueIsOrderedAndDetached() {
        Config c = new Config();
        c.starts.add(new Config.Start("z", 200, true));
        c.starts.add(new Config.Start("x", 500, false));
        c.starts.add(new Config.Start("a", 900, true));
        Queue<Config.Start> sequence = StartPolicy.sequence(c);
        c.starts.get(0).delay = 0;
        assertEquals(200, sequence.remove().delay);
        assertEquals("a", sequence.remove().id);
        assertTrue(sequence.isEmpty());
    }

    @Test public void allowListIncludesVisibleAndActiveOnly() {
        Config c = new Config();
        c.apps.add(new Config.App("a", "", true));
        c.apps.add(new Config.App("b", "", false));
        c.starts.add(new Config.Start("c", 1, true));
        Config snapshot = c.copy();
        c.apps.get(0).visible = false;
        assertTrue(snapshot.allowed("a"));
        assertFalse(snapshot.allowed("b"));
        assertTrue(snapshot.allowed("c"));
        assertFalse(snapshot.allowed("other"));
    }
}
