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
                                                                    )
                                                                    .then(
                                                                            CommandManager.argument(
                                                                                            "altura",
                                                                                            IntegerArgumentType.integer(1, 20)
                                                                                    )
                                                                                    .executes(c ->
                                                                                            createArena(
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
                                                                    )
                                                                    .executes(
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
                                                                    )
                                                                    .executes(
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
            ServerCommandSource s,
            int radius,
            int height
    ) {

        if (!(s.getEntity() instanceof PlayerEntity p)) {
            return 0;
        }

        ARENAS.put(
                p.getUuid(),
                new ArenaData(
                        (ServerWorld) p.getEntityWorld(),
                        p.getBlockPos(),
                        radius,
                        height
                )
        );

        s.sendFeedback(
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

    static int removeArena(ServerCommandSource s) {

        if (s.getEntity() instanceof PlayerEntity p) {
            ARENAS.remove(p.getUuid());
        }

        s.sendFeedback(
                () -> Text.literal("Arena removida."),
                false
        );

        return 1;
    }

    static int arenaInfo(ServerCommandSource s) {

        if (s.getEntity() instanceof PlayerEntity p) {

            ArenaData a = ARENAS.get(p.getUuid());

            s.sendFeedback(
                    () -> Text.literal(
                            a == null
                                    ? "Nenhuma arena."
                                    : "Raio: "
                                    + a.radius()
                                    + " | Altura: "
                                    + a.height()
                    ),
                    false
            );
        }

        return 1;
    }

    static int start(ServerCommandSource s) {

        if (!(s.getEntity() instanceof PlayerEntity p)) {
            return 0;
        }

        if (!ARENAS.containsKey(p.getUuid())) {

            s.sendError(
                    Text.literal("Crie a arena primeiro.")
            );

            return 0;
        }

        MATCHES.put(
                p.getUuid(),
                new MatchData(1, true)
        );

        p.setInvulnerable(true);

        p.sendMessage(
                Text.literal("§e3... 2... 1... §aGO!"),
                false
        );

        ServerWorld world =
                (ServerWorld) p.getEntityWorld();

        SumoBotEntity bot =
                SUMO_BOT.create(
                        world,
                        net.minecraft.entity.SpawnReason.TRIGGERED
                );

        if (bot != null) {

            bot.refreshPositionAndAngles(
                    p.getX() + 2,
                    p.getY(),
                    p.getZ(),
                    p.getYaw(),
                    0
            );

            world.spawnEntity(bot);
        }

        return 1;
    }

    static int toggleMovement(ServerCommandSource s) {

        if (s.getEntity() instanceof PlayerEntity p) {

            MatchData m =
                    MATCHES.get(p.getUuid());

            if (m != null) {
                m.movement = !m.movement;
            }

            s.sendFeedback(
                    () -> Text.literal(
                            m == null
                                    ? "Nenhum treino."
                                    : "Movimento: "
                                    + m.movement
                    ),
                    false
            );
        }

        return 1;
    }

    static int combo(ServerCommandSource s) {

        if (s.getEntity() instanceof PlayerEntity p) {

            MatchData m =
                    MATCHES.get(p.getUuid());

            s.sendFeedback(
                    () -> Text.literal(
                            "Golpes: "
                                    + (m == null ? 0 : m.hits)
                    ),
                    false
            );
        }

        return 1;
    }

    static int setLevel(
            ServerCommandSource s,
            int n
    ) {

        if (s.getEntity() instanceof PlayerEntity p) {

            MatchData m =
                    MATCHES.computeIfAbsent(
                            p.getUuid(),
                            u -> new MatchData(1, true)
                    );

            m.level = n;

            s.sendFeedback(
                    () -> Text.literal(
                            "Nível " + n + "/5."
                    ),
                    false
            );
        }

        return 1;
    }

    static int setRounds(
            ServerCommandSource s,
            int n
    ) {

        if (s.getEntity() instanceof PlayerEntity p) {

            MatchData m =
                    MATCHES.computeIfAbsent(
                            p.getUuid(),
                            u -> new MatchData(n, true)
                    );

            m.totalRounds = n;

            s.sendFeedback(
                    () -> Text.literal(
                            "Rounds: " + n
                    ),
                    false
            );
        }

        return 1;
    }

    static int stop(ServerCommandSource s) {

        if (s.getEntity() instanceof PlayerEntity p) {
            finish(p, "Treino encerrado.");
        }

        return 1;
    }

    static int reset(ServerCommandSource s) {

        if (s.getEntity() instanceof PlayerEntity p) {

            finish(
                    p,
                    "Resetado."
            );

            MATCHES.remove(p.getUuid());
            ARENAS.remove(p.getUuid());
        }

        return 1;
    }

    static int help(ServerCommandSource s) {

        s.sendFeedback(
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
            PlayerEntity p,
            String msg
    ) {

        p.setInvulnerable(false);

        MATCHES.remove(p.getUuid());

        p.sendMessage(
                Text.literal("§c" + msg),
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
    ) {}
}
