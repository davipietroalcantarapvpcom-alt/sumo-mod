package br.com.sumotrainer;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public class SumoBotEntity extends PathAwareEntity {

    private int attackTimer = 0;
    private int strafeTimer = 0;
    private double strafe = 1;

    protected SumoBotEntity(
            EntityType<? extends PathAwareEntity> type,
            net.minecraft.world.World world
    ) {
        super(type, world);

        setCustomName(net.minecraft.text.Text.literal("Sumo Bot"));
        setCustomNameVisible(true);
    }

    @Override
    public void tick() {
        super.tick();

        if (getEntityWorld().isClient()) {
            return;
        }

        PlayerEntity p = target();

        if (p == null) {
            return;
        }

        SumoTrainerMod.MatchData m =
                SumoTrainerMod.MATCHES.get(p.getUuid());

        if (m == null) {
            return;
        }

        // Mantém o bot com vida cheia durante o treino.
        heal(1000.0f);

        double dx = p.getX() - getX();
        double dz = p.getZ() - getZ();

        double dist = Math.sqrt(dx * dx + dz * dz);

        /*
         * MOVIMENTO
         *
         * O bot fica circulando o jogador e muda
         * de lado periodicamente.
         */
        if (m.movement) {

            strafeTimer++;

            if (strafeTimer >= Math.max(6, 20 - m.level * 2)) {
                strafeTimer = 0;
                strafe = -strafe;
            }

            double len = Math.max(0.001, dist);

            double nx = dx / len;
            double nz = dz / len;

            double sx = -nz * strafe;
            double sz = nx * strafe;

            double speed = 0.10 + m.level * 0.035;

            Vec3d velocity = new Vec3d(
                    nx * speed + sx * speed * 0.55,
                    getVelocity().y,
                    nz * speed + sz * speed * 0.55
            );

            // Impede o bot de andar sozinho para fora da arena.
            if (!nearEdge(velocity, p)) {
                setVelocity(velocity);
            }
        }

        /*
         * ATAQUE
         *
         * O ataque possui um intervalo entre golpes.
         */
        attackTimer++;

        int cooldown = Math.max(10, 22 - m.level * 2);

        if (attackTimer >= cooldown && dist < 2.4) {

            attackTimer = 0;

            double power = 0.35 + m.level * 0.10;

            targetKnockback(p, dx, dz, power);
        }

        /*
         * Verifica se o jogador saiu da arena.
         */
        if (outside(p)) {
            SumoTrainerMod.finish(
                    p,
                    "Você saiu da arena!"
            );

            discard();
        }
    }

    private void targetKnockback(
            PlayerEntity p,
            double dx,
            double dz,
            double power
    ) {
        double len = Math.max(
                0.001,
                Math.sqrt(dx * dx + dz * dz)
        );

        p.takeKnockback(
                power,
                -dx / len,
                -dz / len
        );
    }

    private PlayerEntity target() {

        if (!(getEntityWorld() instanceof ServerWorld sw)) {
            return null;
        }

        for (PlayerEntity p : sw.getPlayers()) {

            if (SumoTrainerMod.MATCHES.containsKey(p.getUuid())) {
                return p;
            }
        }

        return null;
    }

    private boolean nearEdge(
            Vec3d velocity,
            PlayerEntity p
    ) {

        var arena =
                SumoTrainerMod.ARENAS.get(p.getUuid());

        if (arena == null) {
            return true;
        }

        double x = getX() + velocity.x;
        double z = getZ() + velocity.z;

        double radius = Math.hypot(
                x - arena.center().getX(),
                z - arena.center().getZ()
        );

        return radius > arena.radius() - 1.2;
    }

    private boolean outside(PlayerEntity p) {

        var arena =
                SumoTrainerMod.ARENAS.get(p.getUuid());

        if (arena == null) {
            return false;
        }

        double distance = Math.hypot(
                p.getX() - arena.center().getX(),
                p.getZ() - arena.center().getZ()
        );

        return distance > arena.radius() + 0.5;
    }

    public void onPlayerHit() {

        PlayerEntity p = target();

        if (p != null) {

            var match =
                    SumoTrainerMod.MATCHES.get(p.getUuid());

            if (match != null) {
                match.hits++;
            }
        }
    }
}
