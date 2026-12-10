package com.unseensmp.donations;

import net.minecraft.component.type.FireworkExplosionComponent;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class Animations {
    private Animations() {}

    /** Where an animation plays. */
    private record Spot(ServerWorld world, double x, double z, double ground) {
        static Spot of(MinecraftServer s, String donor) {
            ServerWorld w = s.getOverworld();
            double x, z;
            ServerPlayerEntity p = "donor".equalsIgnoreCase(Config.get().location)
                ? s.getPlayerManager().getPlayer(donor) : null;
            if (p != null) {
                w = p.getServerWorld();
                x = p.getX();
                z = p.getZ();
            } else {
                BlockPos sp = w.getSpawnPos();
                x = sp.getX() + 0.5;
                z = sp.getZ() + 0.5;
            }
            return new Spot(w, x, z, groundAt(w, x, z));
        }
    }

    public static void play(MinecraftServer server, String rawName, double amount) {
        Config c = Config.get();
        String name = clean(rawName);
        String money = String.format(Locale.US, "$%,.0f", amount);
        Spot spot = Spot.of(server, name);

        if (amount >= c.raid) raid(server, spot, name, money);
        else if (amount >= c.nuke) nuke(server, spot, name, money);
        else if (amount >= c.crazy) crazy(server, spot, name, money);
        else if (amount >= c.basic) basic(server, spot, name, money);
        else announce(server, name, money, Formatting.GREEN);
    }

    // ------------------------------------------------------------------ tiers

    private static void basic(MinecraftServer s, Spot sp, String name, String money) {
        announce(s, name, money, Formatting.GREEN);
        Fx.title(s, Text.literal(name).formatted(Formatting.GOLD, Formatting.BOLD),
            Text.literal("donated " + money + "!").formatted(Formatting.GREEN), 10, 70, 20);
        Fx.sound(s, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        Fx.nameTag(sp.world(), sp.x(), sp.ground() + 24, sp.z(), name, money, 8f, 20 * 10);

        Scheduler.repeat(12, 8, i -> {
            for (int k = 0; k < 2; k++) {
                boolean g = ThreadLocalRandom.current().nextBoolean();
                Fx.firework(sp.world(), sp.x() + rnd(-12, 12), sp.ground() + 20 + rnd(0, 8), sp.z() + rnd(-12, 12),
                    g ? 0x55FF55 : 0xFFFF55, g ? 0xFFFF55 : 0x55FF55,
                    FireworkExplosionComponent.Type.LARGE_BALL);
            }
        });
    }

    private static void crazy(MinecraftServer s, Spot sp, String name, String money) {
        announce(s, name, money, Formatting.RED);
        Fx.title(s, Text.literal("\u2605 " + name + " \u2605").formatted(Formatting.RED, Formatting.BOLD),
            Text.literal("donated " + money + "!!").formatted(Formatting.YELLOW), 5, 100, 20);
        Fx.sound(s, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1f, 1f);
        Fx.nameTag(sp.world(), sp.x(), sp.ground() + 32, sp.z(), name, money, 12f, 20 * 14);

        FireworkExplosionComponent.Type[] types = FireworkExplosionComponent.Type.values();
        Scheduler.repeat(200, 1, t -> {
            ServerWorld w = sp.world();
            if (t % 4 == 0) {
                for (int k = 0; k < 3; k++) {
                    Fx.firework(w, sp.x() + rnd(-18, 18), sp.ground() + 20 + rnd(0, 14), sp.z() + rnd(-18, 18),
                        randColor(), randColor(), types[ThreadLocalRandom.current().nextInt(types.length)]);
                }
            }
            if (t % 20 == 0) {
                Fx.lightning(w, sp.x() + rnd(-20, 20), sp.ground(), sp.z() + rnd(-20, 20));
                Fx.sound(s, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f, 1f);
            }
            if (t % 10 == 0) {
                Fx.particles(w, ParticleTypes.FIREWORK, sp.x(), sp.ground() + 1, sp.z(), 60, 5, 1, 5, 0.1);
            }
            for (int strand = 0; strand < 2; strand++) {
                double a = t * 0.35 + strand * Math.PI;
                double y = sp.ground() + (t % 60) * 0.6;
                Fx.particles(w, strand == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                    sp.x() + Math.cos(a) * 6, y, sp.z() + Math.sin(a) * 6, 2, 0, 0, 0, 0.01);
            }
        });
    }

    private static void nuke(MinecraftServer s, Spot sp, String name, String money) {
        announce(s, name, money, Formatting.DARK_RED);
        Fx.title(s, Text.literal("\u2622 NUKE INCOMING \u2622").formatted(Formatting.DARK_RED, Formatting.BOLD),
            Text.literal(name + " donated " + money + "!").formatted(Formatting.GOLD), 5, 80, 10);

        Fx.countdown(s, Text.literal("\u2622 NUKE INCOMING \u2014 " + name + " \u2622").formatted(Formatting.RED, Formatting.BOLD),
            100, () -> dropNuke(sp.world(), sp.x(), sp.z(), 60, 1.0f, () ->
                Fx.nameTag(sp.world(), sp.x(), sp.ground() + 48, sp.z(), name, money, 16f, 20 * 20)));
    }

    private static void raid(MinecraftServer s, Spot sp, String name, String money) {
        Config c = Config.get();
        announce(s, name, money, Formatting.DARK_RED);
        Fx.title(s, Text.literal("\u2622 NUKE RAID \u2622").formatted(Formatting.DARK_RED, Formatting.BOLD),
            Text.literal(name + " donated " + money + "!!!").formatted(Formatting.GOLD), 5, 120, 20);
        Fx.sound(s, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1f, 0.5f);
        Fx.nameTag(sp.world(), sp.x(), sp.ground() + 70, sp.z(), name, money, 25f, 20 * 50);

        Fx.countdown(s, Text.literal("\u2622 NUKE RAID \u2014 " + name + " \u2622").formatted(Formatting.DARK_RED, Formatting.BOLD),
            160, () -> {
                int n = Math.max(1, c.raidNukes);
                for (int i = 0; i < n; i++) {
                    final boolean last = i == n - 1;
                    Scheduler.later(i * 20, () -> {
                        double x = sp.x(), z = sp.z();
                        if (!last) {
                            double ang = rnd(0, Math.PI * 2);
                            double r = Math.sqrt(ThreadLocalRandom.current().nextDouble()) * c.raidRadius;
                            x += Math.cos(ang) * r;
                            z += Math.sin(ang) * r;
                        }
                        dropNuke(sp.world(), x, z, last ? 60 : 40, last ? 2.5f : 1.0f, null);
                    });
                }
            });
    }

    // ------------------------------------------------------------ nuke visuals

    private static void dropNuke(ServerWorld w, double x, double z, int fallTicks, float scale, Runnable afterImpact) {
        double ground = groundAt(w, x, z);
        double top = ground + 110;
        String tag = "ud_bomb" + Fx.nextId();
        float size = 4f * scale;

        Fx.cmd(w, String.format(Locale.US,
            "summon minecraft:block_display %f %f %f {block_state:{Name:\"minecraft:tnt\"},Tags:[\"%s\"],"
                + "teleport_duration:1,view_range:8f,transformation:{left_rotation:[0f,0f,0f,1f],"
                + "right_rotation:[0f,0f,0f,1f],translation:[%sf,0f,%sf],scale:[%sf,%sf,%sf]}}",
            x, top, z, tag, -size / 2, -size / 2, size, size, size));

        Scheduler.repeat(fallTicks, 1, i -> {
            double y = top - (top - ground) * (i + 1.0) / fallTicks;
            Fx.cmd(w, String.format(Locale.US, "tp @e[type=minecraft:block_display,tag=%s,limit=1] %f %f %f", tag, x, y, z));
            Fx.particles(w, ParticleTypes.FLAME, x, y + 1, z, 6, 0.4, 0.4, 0.4, 0.02);
            Fx.particles(w, ParticleTypes.LARGE_SMOKE, x, y + 3, z, 4, 0.4, 1.5, 0.4, 0.02);
        });

        Scheduler.later(fallTicks, () -> {
            Fx.cmd(w, "kill @e[type=minecraft:block_display,tag=" + tag + "]");
            detonate(w, x, ground, z, scale);
            if (afterImpact != null) afterImpact.run();
        });
    }

    /** Shockwave + fireball + mushroom cloud. Particles and sound only. */
    private static void detonate(ServerWorld w, double x, double g, double z, float s) {
        MinecraftServer srv = w.getServer();
        Fx.sound(srv, SoundEvents.ENTITY_GENERIC_EXPLODE, 3f, 0.5f);
        Fx.sound(srv, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 3f, 0.6f);
        Fx.lightning(w, x, g, z);
        Fx.particles(w, ParticleTypes.FLASH, x, g + 3, z, 20, 4 * s, 3 * s, 4 * s, 0);
        Fx.particles(w, ParticleTypes.EXPLOSION_EMITTER, x, g + 3, z, (int) (10 * s), 6 * s, 3 * s, 6 * s, 0);

        // expanding shockwave ring
        Scheduler.repeat(25, 1, t -> {
            double r = (t + 1) * 2.2 * s;
            int pts = (int) Math.min(180, r * 6);
            for (int k = 0; k < pts; k++) {
                double a = Math.PI * 2 * k / pts;
                Fx.particles(w, ParticleTypes.CLOUD, x + Math.cos(a) * r, g + 1, z + Math.sin(a) * r, 1, 0, 0.3, 0, 0.02);
            }
        });

        // stem
        double stemH = 32 * s;
        Scheduler.repeat(35, 1, t -> {
            double y = g + stemH * (t / 34.0);
            Fx.particles(w, ParticleTypes.FLAME, x, y, z, 10, 0.9 * s, 0.4, 0.9 * s, 0.03);
            Fx.particles(w, ParticleTypes.LARGE_SMOKE, x, y, z, 8, 1.2 * s, 0.4, 1.2 * s, 0.02);
        });

        // cap
        double capR = 11 * s;
        Scheduler.later(30, () -> Scheduler.repeat(30, 1, t -> {
            double top = g + stemH;
            Fx.particles(w, ParticleTypes.FLAME, x, top, z, 60, capR, capR * 0.35, capR, 0.04);
            Fx.particles(w, ParticleTypes.LARGE_SMOKE, x, top + capR * 0.2, z, 60, capR * 1.1, capR * 0.3, capR * 1.1, 0.02);
        }));
    }

    // ---------------------------------------------------------------- helpers

    private static void announce(MinecraftServer s, String name, String money, Formatting color) {
        Fx.chat(s, Text.literal("\u2605 ").formatted(Formatting.GOLD)
            .append(Text.literal(name).formatted(Formatting.YELLOW, Formatting.BOLD))
            .append(Text.literal(" donated " + money + "! Thank you!").formatted(color)));
    }

    private static String clean(String raw) {
        String n = raw.replaceAll("[^A-Za-z0-9_ .\\-]", "");
        if (n.length() > 32) n = n.substring(0, 32);
        return n.isBlank() ? "Anonymous" : n;
    }

    private static double groundAt(ServerWorld w, double x, double z) {
        return w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
    }

    private static double rnd(double lo, double hi) {
        return ThreadLocalRandom.current().nextDouble(lo, hi);
    }

    private static int randColor() {
        return ThreadLocalRandom.current().nextInt(0x1000000);
    }
}
