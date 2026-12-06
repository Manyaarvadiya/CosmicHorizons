package net.distant.cosmos.core.registry;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.core.weather.CosmosWeatherManager;
import net.distant.cosmos.core.weather.CosmosWeatherType;
import net.distant.cosmos.core.weather.storm.CosmosStormManager;
import net.distant.cosmos.core.weather.storm.StormType;
import net.distant.cosmos.core.util.CosmosDebug;
import net.distant.cosmos.core.util.CosmosTeleport;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber
public class CosmosCommands {

    public enum Direction {
        UP(0, 1, 0), DOWN(0, -1, 0),
        NORTH(0, 0, -1), SOUTH(0, 0, 1),
        EAST(1, 0, 0), WEST(-1, 0, 0);

        public final float dx, dy, dz;

        Direction(float dx, float dy, float dz) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
        }
    }

    public static class ObjectInfo {
        public final String name;
        public final Vector3f position, rotation, scale;

        public ObjectInfo(String name, Vector3f position, Vector3f rotation, Vector3f scale) {
            this.name = name;
            this.position = position;
            this.rotation = rotation;
            this.scale = scale;
        }
    }

    private static final SuggestionProvider<CommandSourceStack> SYSTEM_SUGGESTIONS =
            (ctx, builder) -> {
                for (StarScape ss : Cosmos.getAllStarScapes())
                    builder.suggest(ss.name.replace(' ', '_'));
                return builder.buildFuture();
            };

    private static final SuggestionProvider<CommandSourceStack> OBJECT_SUGGESTIONS =
            (ctx, builder) -> {
                String sysArg = null;
                try { sysArg = StringArgumentType.getString(ctx, "system"); }
                catch (IllegalArgumentException ignored) {}

                StarScape ss = sysArg != null ? CosmosTeleport.findStarScape(sysArg) : Cosmos.getCurrent();
                if (ss != null) {
                    ss.stars().forEach(o -> builder.suggest(o.name.replace(' ', '_')));
                    ss.planets().forEach(o -> builder.suggest(o.name.replace(' ', '_')));
                    ss.blackHoles().forEach(o -> builder.suggest(o.name.replace(' ', '_')));
                }
                return builder.buildFuture();
            };

    private static final SuggestionProvider<CommandSourceStack> DIRECTION_SUGGESTIONS =
            (ctx, builder) -> {
                for (Direction d : Direction.values()) builder.suggest(d.name().toLowerCase());
                return builder.buildFuture();
            };

    @SubscribeEvent
    public static void registerCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("cosmos")
                        .requires(s -> s.hasPermission(4))

                        .then(Commands.literal("debug")
                                .executes(ctx -> executeDebug(ctx.getSource())))

                        .then(Commands.literal("tp")
                                .then(Commands.argument("system", StringArgumentType.string())
                                        .suggests(SYSTEM_SUGGESTIONS)
                                        .then(Commands.argument("object", StringArgumentType.string())
                                                .suggests(OBJECT_SUGGESTIONS)
                                                .then(Commands.argument("direction", StringArgumentType.word())
                                                        .suggests(DIRECTION_SUGGESTIONS)
                                                        .then(Commands.argument("distance", DoubleArgumentType.doubleArg(0))
                                                                .executes(ctx -> executeTp(
                                                                        ctx.getSource(),
                                                                        StringArgumentType.getString(ctx, "system"),
                                                                        StringArgumentType.getString(ctx, "object"),
                                                                        StringArgumentType.getString(ctx, "direction"),
                                                                        DoubleArgumentType.getDouble(ctx, "distance"))))))))

                        .then(Commands.literal("weather")
                                .then(Commands.literal("clear")
                                        .executes(ctx -> executeClear(ctx.getSource())))
                                .then(Commands.literal("start")
                                        .then(Commands.literal("meteor")
                                                .then(Commands.literal("shower")
                                                        .executes(ctx -> executeMeteor(ctx.getSource(), CosmosWeatherType.METEOR_SHOWER)))
                                                .then(Commands.literal("crash")
                                                        .executes(ctx -> executeMeteor(ctx.getSource(), CosmosWeatherType.METEOR_CRASH))))
                                        .then(Commands.literal("tornado")
                                                .executes(ctx -> executeStorm(ctx.getSource(), StormType.TORNADO)))
                                        .then(Commands.literal("twister")
                                                .executes(ctx -> executeStorm(ctx.getSource(), StormType.TWISTER)))
                                        .then(Commands.literal("thunder")
                                                .executes(ctx -> executeStorm(ctx.getSource(), StormType.THUNDER)))))
        );
    }

    private static int executeDebug(CommandSourceStack source) {
        boolean on = CosmosDebug.toggle();
        source.sendSuccess(() -> Component.literal(on ? "Debug mode ON" : "Debug mode OFF")
                .withStyle(on ? ChatFormatting.YELLOW : ChatFormatting.GREEN), false);
        return 1;
    }

    private static int executeTp(CommandSourceStack source, String systemName,
                                  String objectName, String directionStr, double distance) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can use this command."));
            return 0;
        }

        Direction direction;
        try {
            direction = Direction.valueOf(directionStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("Unknown direction '" + directionStr + "'."));
            return 0;
        }

        StarScape targetSS = CosmosTeleport.findStarScape(systemName);
        if (targetSS == null) {
            source.sendFailure(Component.literal("No system named '" + systemName + "'."));
            return 0;
        }

        ObjectInfo info = CosmosTeleport.findObject(targetSS, objectName);
        if (info == null) {
            source.sendFailure(Component.literal("No object named '" + objectName + "'."));
            return 0;
        }

        Vec3 dest = CosmosTeleport.computeDestination(info, direction, distance);
        String targetDimId = targetSS.dimensionId;
        String currentDimId = player.level().dimension().location().toString();

        if (targetDimId != null && !currentDimId.equals(targetDimId)) {
            ServerLevel targetLevel = null;
            for (ServerLevel level : source.getServer().getAllLevels()) {
                if (level.dimension().location().toString().equals(targetDimId)) {
                    targetLevel = level;
                    break;
                }
            }
            if (targetLevel == null) {
                source.sendFailure(Component.literal("Dimension '" + targetDimId + "' is not loaded."));
                return 0;
            }
            player.teleportTo(targetLevel, dest.x, dest.y, dest.z, player.getYRot(), player.getXRot());
        } else {
            player.teleportTo(player.serverLevel(), dest.x, dest.y, dest.z, player.getYRot(), player.getXRot());
        }

        return 1;
    }

    private static int executeMeteor(CommandSourceStack source, CosmosWeatherType type) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can use this command."));
            return 0;
        }

        CosmosWeatherManager.start(player.serverLevel(), player.blockPosition(), type);
        source.sendSuccess(() -> Component.literal("Started " + type.name().toLowerCase().replace('_', ' ') + "."), false);
        return 1;
    }

    private static int executeStorm(CommandSourceStack source, StormType type) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can use this command."));
            return 0;
        }

        if (!CosmosStormManager.start(player.serverLevel(), player.blockPosition(), type)) {
            source.sendFailure(Component.literal("No loaded ground to start a " + type.name().toLowerCase() + " on."));
            return 0;
        }

        source.sendSuccess(() -> Component.literal("Started " + type.name().toLowerCase() + "."), false);
        return 1;
    }

    // works from the console too, it just uses the level the command runs in
    private static int executeClear(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        int cleared = CosmosStormManager.clear(level) + CosmosWeatherManager.clear(level);
        source.sendSuccess(() -> Component.literal(cleared > 0 ? "Weather cleared." : "Nothing to clear."), false);
        return cleared > 0 ? 1 : 0;
    }
}
