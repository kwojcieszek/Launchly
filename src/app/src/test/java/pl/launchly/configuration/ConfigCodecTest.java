package pl.launchly.configuration;

import org.junit.Test;
import java.util.Arrays;
import pl.launchly.models.Config;
import static org.junit.Assert.*;

public class ConfigCodecTest {
    private final ConfigCodec codec = new ConfigCodec();

    @Test public void defaultsForMissingFields() throws Exception {
        Config c = codec.decode("{\"version\":1}", null);
        assertEquals(64, c.icon);
        assertTrue(c.apps.isEmpty());
        assertTrue(c.onBoot);
        assertFalse(c.onFirst);
    }

    @Test public void roundTripKeepsOrderAndAliases() throws Exception {
        Config c = new Config();
        c.apps.add(new Config.App("sample.z", "Łączność", true));
        c.apps.add(new Config.App("sample.a", "", false));
        c.starts.add(new Config.Start("missing.app", 3600000, false));
        c.theme = "dark";
        c.icon = 128;
        c.foreground = "#eeeeee";
        String json = codec.encode(c, null);
        Config copy = codec.decode(json, null);
        assertEquals(json, codec.encode(copy, null));
        assertEquals("Łączność", copy.apps.get(0).alias);
        assertFalse(copy.allowed("missing.app"));
    }

    @Test public void rejectsBrokenInput() {
        for (String json : Arrays.asList("", "null", "[]", "{}", "{version:1}", "{\"version\":1}{}",
                "{\"version\":2}", "{\"version\":true}", "{\"version\":1,}")) {
            assertThrows(json, Exception.class, () -> codec.decode(json, null));
        }
    }

    @Test public void rejectsDuplicateKeysAndExcessiveDepth() {
        assertThrows(Exception.class, () -> codec.decode("{\"version\":2,\"version\":1}", null));
        assertThrows(Exception.class, () -> codec.decode("{\"version\":1,\"bad\":[[[[[[[0]]]]]]]}", null));
    }

    @Test public void rejectsBadValues() {
        for (String value : new String[]{"\"icon\":31", "\"icon\":129", "\"icon\":32.5", "\"columns\":0",
                "\"clock\":\"false\"", "\"background\":\"blue\"", "\"theme\":\"none\"",
                "\"apps\":[{\"id\":\"pl.launchly\"}]", "\"logo\":\"../private\"",
                "\"starts\":[{\"id\":\"demo.a\",\"delay\":-1}]",
                "\"apps\":[{\"id\":\"a.b\"},{\"id\":\"a.b\"}]",
                "\"starts\":[{\"id\":\"a.b\"},{\"id\":\"a.b\"}]"}) {
            assertThrows(value, Exception.class, () -> codec.decode("{\"version\":1," + value + "}", null));
        }
    }

    @Test public void ignoresCredentialsAndPolicy() throws Exception {
        Config c = codec.decode("{\"version\":1,\"pin\":\"000000\",\"managed\":true}", null);
        String result = codec.encode(c, null);
        assertFalse(result.contains("\"pin\""));
        assertFalse(result.contains("managed"));
        assertFalse(result.contains("hash"));
    }

    @Test public void portableImagesContainDataInsteadOfPaths() throws Exception {
        Config c = new Config();
        c.logo = "local-key";
        ConfigCodec.Images images = new ConfigCodec.Images() {
            @Override public byte[] read(String key) {
                assertEquals("local-key", key);
                return new byte[]{1, 2, 3};
            }
            @Override public String store(byte[] bytes, boolean logo) {
                assertTrue(logo);
                assertArrayEquals(new byte[]{1, 2, 3}, bytes);
                return "new-key";
            }
        };
        String portable = codec.encode(c, images);
        assertFalse(portable.contains("local-key"));
        assertEquals("new-key", codec.decode(portable, images).logo);
    }
}
