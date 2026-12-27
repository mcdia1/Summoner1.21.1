package io.github.mcdia1.engender.event;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class TeamCommand {
    private TeamCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("destroyteam").requires(source -> source.getEntity() instanceof ServerPlayer);
        for (String mode : List.of("only", "wild", "not", "all")) {
            root.then(Commands.literal(mode).requires(source -> mode.equals("only") || source.hasPermission(2))
                    .executes(context -> remove(context.getSource(), mode)));
        }
        event.getDispatcher().register(root);
    }

    private static int remove(CommandSourceStack source, String mode) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<EntityFriendlyCreature> selected = new ArrayList<>();
        for (Entity entity : player.serverLevel().getAllEntities()) {
            if (!(entity instanceof EntityFriendlyCreature mob) || mob.isRemoved()) continue;
            boolean match = switch (mode) {
                case "only" -> mob.isOwner(player);
                case "wild" -> mob.isWild();
                case "not" -> !mob.isOwner(player);
                default -> mode.equals("all");
            };
            if (match) selected.add(mob);
        }
        for (var mob : selected) mob.discard();
        source.sendSuccess(() -> Component.translatable("commands.ageofminecraft.destroyteam", selected.size()), true);
        return selected.size();
    }
}
