package br.com.sumotrainer;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SumoTrainerMod implements ModInitializer {

    public static final String MOD_ID = "sumotrainer";

    private static final Identifier SUMO_BOT_ID =
            Identifier.of(MOD_ID, "sumo_bot");

    private static final RegistryKey<EntityType<?>> SUMO_BOT_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, SUMO_BOT_ID);

    public static final EntityType<SumoBotEntity> SUMO_BOT =
            Registry.register(
                    Registries.ENTITY_TYPE,
                    SUMO_BOT_KEY,
                    EntityType.Builder
                            .<SumoBotEntity>create(
                                    SumoBotEntity::new,
                                    SpawnGroup.CREATURE
                            )
                            .dimensions(0.6f, 1.8f)
                            .build(SUMO_BOT_KEY)
            );

    public static final Map<UUID, MatchData> MATCHES =
            new HashMap<>();

    public static final Map<UUID, ArenaData> ARENAS =
            new HashMap<>();

    @Override
    public void onInitialize() {

        FabricDefaultAttributeRegistry.register(
                SUMO_BOT,
                MobEntity.createMobAttributes()
                        .add(EntityAttributes.MAX_HEALTH, 100.0)
                        .add(EntityAttributes.MOVEMENT_SPEED, 0.25)
                        .build()
        );

        ServerLivingEntityEvents.AFTER_DAMAGE.register(
                (entity, source, baseDamage, damage, blocked) -> {
                    if (entity instanceof SumoBotEntity bot) {
                        bot.heal(1000.0f);
                        bot.onPlayerHit();
                    }
                }
        );

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            CommandManager.literal("arena")
                                    .then(
                                            CommandManager.literal("redonta")
                                                    .then(
                                                            CommandManager.argument(
                                                                    "tamanho",
                                                                    IntegerArgumentType.integer(4, 100)
                                                            ).then(
                                                                    CommandManager.argument(
                                                                            "altura",
                                                                            IntegerArgumentType.integer(1, 20)
                                                                    ).executes(
                                                                            c -> createArena(
                                                                                    c.getSource(),
                                                                                    IntegerArgumentType.getInteger(
                                                                                            c,
                                                                                            "tamanho"
                                                                                    ),
                                                                                    IntegerArgumentType.getInteger(
                                                                                            c,
                                                                                            "altura"
                                                                                    )
                                                                            )
                                                                    )
                                                            )
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("remover")
                                                    .executes(
                                                            c -> removeArena(c.getSource())
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("info")
                                                    .executes(
                                                            c -> arenaInfo(c.getSource())
                                                    )
                                    )
                    );

                    dispatcher.register(
                            CommandManager.literal("sumo")
                                    .then(
                                            CommandManager.literal("treino")
                                                    .executes(
                                                            c -> start(c.getSource())
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("movimento")
                                                    .executes(
                                                            c -> toggleMovement(c.getSource())
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("combo")
                                                    .executes(
                                                            c -> combo(c.getSource())
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("nivel")
                                                    .then(
                                                            CommandManager.argument(
                                                                    "nivel",
                                                                    IntegerArgumentType.integer(1, 5)
                                                            ).executes(
                                                                    c -> setLevel(
                                                                            c.getSource(),
                                                                            IntegerArgumentType.getInteger(
                                                                                    c,
                                                                                    "nivel"
                                                                            )
                                                                    )
                                                            )
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("rounds")
                                                    .then(
                                                            CommandManager.argument(
                                                                    "rounds",
                                                                    IntegerArgumentType.integer(1, 5)
                                                            ).executes(
                                                                    c -> setRounds(
                                                                            c.getSource(),
                                                                            IntegerArgumentType.getInteger(
                                                                                    c,
                                                                                    "rounds"
                                                                            )
                                                                    )
                                                            )
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("parar")
                                                    .executes(
                                                            c -> stop(c.getSource())
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("reset")
                                                    .executes(
                                                            c -> reset(c.getSource())
                                                    )
                                    )
                                    .then(
                                            CommandManager.literal("ajuda")
                                                    .executes(
                                                            c -> help(c.getSource())
                                                    )
                                    )
                    );
                }
        );
    }

    static int createArena(
            ServerCommandSource source,
            int radius,
            int height
    ) {

        if (!(source.getEntity() instanceof PlayerEntity player)) {
            return 0;
        }

        ARENAS.put(
                player.getUuid(),
                new ArenaData(
                        (ServerWorld) player.getEntityWorld(),
                        player.getBlockPos(),
                        radius,
                        height
                )
        );

        source.sendFeedback(
                () -> Text.literal(
                        "Arena criada: raio "
                                + radius
                                + ", altura "
                                + height
                ),
                false
        );

        return 1;
    }

    static int removeArena(ServerCommandSource source) {

        if (source.getEntity() instanceof PlayerEntity player) {
            ARENAS.remove(player.getUuid());
        }

        source.sendFeedback(
                () -> Text.literal("Arena removida."),
                false
        );

        return 1;
    }

    static int arenaInfo(ServerCommandSource source) {

        if (source.getEntity() instanceof PlayerEntity player) {

            ArenaData arena = ARENAS.get(player.getUuid());

            if (arena == null) {
                source.sendFeedback(
                        () -> Text.literal("Nenhuma arena."),
                        false
                );
            } else {
                source.sendFeedback(
                        () -> Text.literal(
                                "Raio: "
                                        + arena.radius()
                                        + " | Altura: "
                                        + arena.height()
                        ),
                        false
                );
            }
        }

        return 1;
    }

    static int start(ServerCommandSource source) {

        if (!(source.getEntity() instanceof PlayerEntity player)) {
            return 0;
        }

        if (!ARENAS.containsKey(player.getUuid())) {

            source.sendError(
                    Text.literal("Crie a arena primeiro.")
            );

            return 0;
        }

        MATCHES.put(
                player.getUuid(),
                new MatchData(1, true)
        );

        player.setInvulnerable(true);

        player.sendMessage(
                Text.literal("§e3... 2... 1... §aGO!"),
                false
        );

        ServerWorld world =
                (ServerWorld) player.getEntityWorld();

        SumoBotEntity bot =
                SUMO_BOT.create(
                        world,
                        net.minecraft.entity.SpawnReason.TRIGGERED
                );

        if (bot != null) {

            bot.refreshPositionAndAngles(
                    player.getX() + 2.0,
                    player.getY(),
                    player.getZ(),
                    player.getYaw(),
                    0.0f
            );

            world.spawnEntity(bot);
        }

        return 1;
    }

    static int toggleMovement(ServerCommandSource source) {

        if (source.getEntity() instanceof PlayerEntity player) {

            MatchData match =
                    MATCHES.get(player.getUuid());

            if (match == null) {

                source.sendFeedback(
                        () -> Text.literal("Nenhum treino."),
                        false
                );

                return 1;
            }

            match.movement = !match.movement;

            source.sendFeedback(
                    () -> Text.literal(
                            "Movimento: " + match.movement
                    ),
                    false
            );
        }

        return 1;
    }

    static int combo(ServerCommandSource source) {

        if (source.getEntity() instanceof PlayerEntity player) {

            MatchData match =
                    MATCHES.get(player.getUuid());

            int hits = match == null ? 0 : match.hits;

            source.sendFeedback(
                    () -> Text.literal(
                            "Golpes: " + hits
                    ),
                    false
            );
        }

        return 1;
    }

    static int setLevel(
            ServerCommandSource source,
            int level
    ) {

        if (source.getEntity() instanceof PlayerEntity player) {

            MatchData match =
                    MATCHES.computeIfAbsent(
                            player.getUuid(),
                            uuid -> new MatchData(1, true)
                    );

            match.level = level;

            source.sendFeedback(
                    () -> Text.literal(
                            "Nível " + level + "/5."
                    ),
                    false
            );
        }

        return 1;
    }

    static int setRounds(
            ServerCommandSource source,
            int rounds
    ) {

        if (source.getEntity() instanceof PlayerEntity player) {

            MatchData match =
                    MATCHES.computeIfAbsent(
                            player.getUuid(),
                            uuid -> new MatchData(rounds, true)
                    );

            match.totalRounds = rounds;

            source.sendFeedback(
                    () -> Text.literal(
                            "Rounds: " + rounds
                    ),
                    false
            );
        }

        return 1;
    }

    static int stop(ServerCommandSource source) {

        if (source.getEntity() instanceof PlayerEntity player) {
            finish(player, "Treino encerrado.");
        }

        return 1;
    }

    static int reset(ServerCommandSource source) {

        if (source.getEntity() instanceof PlayerEntity player) {

            finish(player, "Resetado.");

            MATCHES.remove(player.getUuid());
            ARENAS.remove(player.getUuid());
        }

        return 1;
    }

    static int help(ServerCommandSource source) {

        source.sendFeedback(
                () -> Text.literal(
                        "/arena redonta <tamanho> <altura> | "
                                + "/sumo treino | "
                                + "/sumo nivel 1-5 | "
                                + "/sumo rounds 1-5"
                ),
                false
        );

        return 1;
    }

    public static void finish(
            PlayerEntity player,
            String message
    ) {

        player.setInvulnerable(false);

        MATCHES.remove(player.getUuid());

        player.sendMessage(
                Text.literal("§c" + message),
                false
        );
    }

    public static class MatchData {

        public int totalRounds;
        public int level = 1;
        public int hits = 0;
        public boolean movement;

        public MatchData(
                int rounds,
                boolean movement
        ) {
            this.totalRounds = rounds;
            this.movement = movement;
        }
    }

    public record ArenaData(
            ServerWorld world,
            BlockPos center,
            int radius,
            int height
    ) {
    }
}
