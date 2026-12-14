package pl.launchly.models;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class SelectedAppsTest {
    @Test public void includesGridAndDockInConfiguredOrderButNotHiddenOrAutostartOnly() {
        Config config = new Config();
        config.apps.add(new Config.App("phone", "", true, true));
        config.apps.add(new Config.App("hidden", "Alias", false));
        config.apps.add(new Config.App("camera", "", true));
        config.starts.add(new Config.Start("automatic", 0, true));
        config.starts.add(new Config.Start("camera", 100, true));

        assertEquals(List.of("phone", "camera"), config.selectedPackages());
    }

    @Test public void hidingLastIconImmediatelyEmptiesSelectionWithoutChangingAutostart() {
        Config config = new Config();
        config.apps.add(new Config.App("clock", "Alarm", true));
        config.starts.add(new Config.Start("clock", 0, true));
        assertEquals(List.of("clock"), config.selectedPackages());

        config.app("clock").visible = false;
        assertTrue(config.selectedPackages().isEmpty());
        assertTrue(config.allowed("clock"));
    }
}
