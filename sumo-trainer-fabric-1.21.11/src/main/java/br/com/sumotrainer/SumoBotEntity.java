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

    protected SumoBotEntity(EntityType<? extends PathAwareEntity> type, net.minecraft.world.World world) {
        super(type, world);
        setCustomName(net.minecraft.text.Text.literal("Sumo Bot"));
        setCustomNameVisible(true);
    }

    @Override public void tick() {
        super.tick();
        if (getWorld().isClient()) return;
        PlayerEntity p = target();
        if (p == null) return;
        SumoTrainerMod.MatchData m = SumoTrainerMod.MATCHES.get(p.getUuid());
        if (m == null) return;

        heal(1000.0f);
        double dx=p.getX()-getX(), dz=p.getZ()-getZ();
        double dist=Math.sqrt(dx*dx+dz*dz);

        if (m.movement) {
            strafeTimer++;
            if (strafeTimer >= Math.max(6, 20-m.level*2)) { strafeTimer=0; strafe=-strafe; }
            double len=Math.max(0.001,dist), nx=dx/len, nz=dz/len;
            double sx=-nz*strafe, sz=nx*strafe;
            double speed=0.10+m.level*0.035;
            Vec3d v=new Vec3d(nx*speed+sx*speed*.55, getVelocity().y, nz*speed+sz*speed*.55);
            if (!nearEdge(v, p)) setVelocity(v);
        }

        attackTimer++;
        int cooldown=Math.max(10,22-m.level*2);
        if (attackTimer>=cooldown && dist<2.4) {
            attackTimer=0;
            double power=.35+m.level*.10;
            targetKnockback(p, dx, dz, power);
        }
        if (outside(p)) { SumoTrainerMod.finish(p,"Você saiu da arena!"); discard(); }
    }

    private void targetKnockback(PlayerEntity p,double dx,double dz,double power) {
        double len=Math.max(.001,Math.sqrt(dx*dx+dz*dz));
        p.takeKnockback(power,-dx/len,-dz/len);
    }
    private PlayerEntity target() {
        if (!(getWorld() instanceof ServerWorld sw)) return null;
        for (PlayerEntity p:sw.getPlayers()) if (SumoTrainerMod.MATCHES.containsKey(p.getUuid())) return p;
        return null;
    }
    private boolean nearEdge(Vec3d v,PlayerEntity p) {
        var a=SumoTrainerMod.ARENAS.get(p.getUuid()); if(a==null)return true;
        double x=getX()+v.x,z=getZ()+v.z;
        double r=Math.hypot(x-a.center().getX(),z-a.center().getZ());
        return r>a.radius()-1.2;
    }
    private boolean outside(PlayerEntity p) {
        var a=SumoTrainerMod.ARENAS.get(p.getUuid()); if(a==null)return false;
        return Math.hypot(p.getX()-a.center().getX(),p.getZ()-a.center().getZ())>a.radius()+.5;
    }
    public void onPlayerHit() {
        PlayerEntity p=target();
        if(p!=null){var m=SumoTrainerMod.MATCHES.get(p.getUuid());if(m!=null)m.hits++;}
    }
}
