package com.unseensmp.donations;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UnseenDonations implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("UnseenDonations");

    @Override
    public void onInitialize() {
        Config.load();

        ServerTickEvents.END_SERVER_TICK.register(server -> Scheduler.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Scheduler.clear());

        // /donation <name> <amount>   (op level 2 or console, so Tebex can run it)
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("donation")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("name", StringArgumentType.word())
                    .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg(0))
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            double amount = DoubleArgumentType.getDouble(ctx, "amount");
                            Animations.play(ctx.getSource().getServer(), name, amount);
                            ctx.getSource().sendFeedback(
                                () -> Text.literal("Playing donation animation for " + name + " (" + amount + ")"), true);
                            return 1;
                        })))));

        LOG.info("Unseen Donations loaded. Use: /donation <name> <amount>");
    }
}
