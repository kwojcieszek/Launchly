package pl.launchly.services;

import java.util.ArrayDeque;
import java.util.Queue;
import pl.launchly.models.Config;

public final class StartPolicy {
    private boolean consumed;

    public boolean consume(Config config, boolean reboot, boolean fresh) {
        if (consumed) return false;
        consumed = true;
        return shouldRun(config, reboot, fresh);
    }

    public static boolean shouldRun(Config config, boolean reboot, boolean fresh) {
        return (config.onBoot && reboot) || (config.onFirst && fresh);
    }

    public static Queue<Config.Start> sequence(Config config) {
        Queue<Config.Start> queue = new ArrayDeque<>();
        for (Config.Start start : config.starts) {
            if (start.enabled) queue.add(new Config.Start(start.id, start.delay, true));
        }
        return queue;
    }
}
