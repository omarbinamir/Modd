package com.unseensmp.donations;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Tiny tick scheduler. Everything runs on the server thread. */
public final class Scheduler {
    private record Task(long runAt, Runnable run) {}

    private static final List<Task> tasks = new ArrayList<>();
    private static final List<Task> pending = new ArrayList<>();
    private static long now = 0;

    private Scheduler() {}

    public static void later(int delayTicks, Runnable r) {
        pending.add(new Task(now + Math.max(delayTicks, 1), r));
    }

    /** Runs body(0..times-1), one call every {@code interval} ticks. */
    public static void repeat(int times, int interval, IntConsumer body) {
        for (int i = 0; i < times; i++) {
            final int j = i;
            later(i * interval, () -> body.accept(j));
        }
    }

    public static void tick() {
        now++;
        tasks.addAll(pending);
        pending.clear();
        List<Task> due = new ArrayList<>();
        tasks.removeIf(t -> {
            if (t.runAt() <= now) { due.add(t); return true; }
            return false;
        });
        for (Task t : due) {
            try {
                t.run().run();
            } catch (Throwable e) {
                UnseenDonations.LOG.error("Animation task failed", e);
            }
        }
    }

    public static void clear() {
        tasks.clear();
        pending.clear();
    }
}
