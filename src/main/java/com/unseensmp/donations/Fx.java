package com.unseensmp.donations;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworkExplosionComponent;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/** Low-level effect helpers. Everything here is visual only: no block damage, no entity damage. */
public final class Fx {
    private static final AtomicInteger IDS = new AtomicInteger();

    private Fx() {}

    public static int nextId() {
        return IDS.incrementAndGet();
    }

    public static void chat(MinecraftServer s, Text text) {
        s.getPlayerManager().broadcast(text, false);
    }

    public static void title(MinecraftServer s, Text title, Text subtitle, int in, int stay, int out) {
        for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
            p.networkHandler.sendPacket(new TitleFadeS2CPacket(in, stay, out));
            p.networkHandler.sendPacket(new SubtitleS2CPacket(subtitle));
            p.networkHandler.sendPacket(new TitleS2CPacket(title));
        }
    }

    /** Plays a sound to every player on the server, at their own position. */
    public static void sound(MinecraftServer s, SoundEvent e, float vol, float pitch) {
        for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
            p.playSoundToPlayer(e, SoundCategory.MASTER, vol, pitch);
        }
    }

    public static void sound(MinecraftServer s, RegistryEntry<SoundEvent> e, float vol, float pitch) {
        sound(s, e.value(), vol, pitch);
    }

    /** Particles that every player in the world sees, however far away. */
    public static void particles(ServerWorld w, ParticleEffect p, double x, double y, double z,
                                 int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayerEntity pl : w.getPlayers()) {
            w.spawnParticles(pl, p, true, x, y, z, count, dx, dy, dz, speed);
        }
    }

    public static void cmd(ServerWorld w, String command) {
        MinecraftServer s = w.getServer();
        s.getCommandManager().executeWithPrefix(s.getCommandSource().withWorld(w).withSilent(), command);
    }

    public static void firework(ServerWorld w, double x, double y, double z,
                                int color, int fade, FireworkExplosionComponent.Type type) {
        FireworkExplosionComponent ex = new FireworkExplosionComponent(
            type, IntList.of(color), IntList.of(fade), true, true);
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        stack.set(DataComponentTypes.FIREWORKS, new FireworksComponent(0, List.of(ex)));
        w.spawnEntity(new FireworkRocketEntity(w, x, y, z, stack));
    }

    public static void lightning(ServerWorld w, double x, double y, double z) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w, SpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.refreshPositionAfterTeleport(x, y, z);
        bolt.setCosmetic(true); // no fire, no damage
        w.spawnEntity(bolt);
    }

    /** Giant floating "NAME  $amount" text that every player can see from far away. */
    public static void nameTag(ServerWorld w, double x, double y, double z,
                               String name, String money, float scale, int lifeTicks) {
        String tag = "ud_t" + nextId();
        cmd(w, String.format(Locale.US,
            "summon minecraft:text_display %f %f %f {text:'[{\"text\":\"%s\",\"color\":\"gold\",\"bold\":true},"
                + "{\"text\":\"  %s\",\"color\":\"green\"}]',billboard:\"center\",see_through:1b,shadow:1b,"
                + "background:0,view_range:8f,Tags:[\"%s\"],transformation:{left_rotation:[0f,0f,0f,1f],"
                + "right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%sf,%sf,%sf]}}",
            x, y, z, name, money, tag, scale, scale, scale));
        Scheduler.later(lifeTicks, () -> cmd(w, "kill @e[type=minecraft:text_display,tag=" + tag + "]"));
    }

    /** Red boss bar that counts down with a siren, then runs {@code done}. */
    public static void countdown(MinecraftServer s, Text title, int ticks, Runnable done) {
        ServerBossBar bar = new ServerBossBar(title, BossBar.Color.RED, BossBar.Style.NOTCHED_20);
        for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) bar.addPlayer(p);
        Scheduler.repeat(ticks, 1, i -> {
            bar.setPercent(Math.max(0f, 1f - (i + 1f) / ticks));
            if (i % 10 == 0) {
                sound(s, net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_PLING, 1.0f, (i / 10) % 2 == 0 ? 0.6f : 0.95f);
            }
        });
        Scheduler.later(ticks, () -> {
            bar.clearPlayers();
            done.run();
        });
    }
}
