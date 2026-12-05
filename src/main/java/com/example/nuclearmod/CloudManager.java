package com.example.nuclearmod;

import java.util.Iterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Radiation zones, the drifting radioactive cloud and contamination of the land under it. */
public class CloudManager {
    static long zoneLife() { return NukeConfig.RADIATION_DAYS.get() * 24000L; }
    static long cloudLife() { return NukeConfig.CLOUD_DAYS.get() * 24000L; }
    static double cloudRadius(NukeData.Cloud c, long now) {
        double f = Math.min(1.0, (double) (now - c.start) / cloudLife());
        return c.R * (1.2 + 1.8 * f);
    }

    public static double zoneIntensity(ServerLevel l, NukeData d, Vec3 p) {
        long now = l.getGameTime();
        double sum = 0;
        for (NukeData.Zone z : d.zones) {
            double dist = Math.hypot(p.x - z.x, p.z - z.z), zr = z.R * 2.2;
            double f = (double) (now - z.start) / zoneLife();
            if (dist > zr || f >= 1) continue;
            int surf = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(p.x), (int) Math.floor(p.z));
            if (p.y < surf - 6) continue; // deep underground (a bunker) is safe
            sum += 10 * (1 - dist / zr) * (1 - f);
        }
        return sum;
    }

    public static double cloudIntensity(ServerLevel l, NukeData d, Vec3 p) {
        long now = l.getGameTime();
        double sum = 0;
        for (NukeData.Cloud c : d.clouds) {
            double rc = cloudRadius(c, now), dist = Math.hypot(p.x - c.x, p.z - c.z);
            double f = (double) (now - c.start) / cloudLife();
            if (dist > rc || f >= 1) continue;
            if (!l.canSeeSky(BlockPos.containing(p))) continue; // a roof protects from the cloud
            sum += 4 * (1 - dist / rc) * (1 - 0.7 * f);
        }
        return sum;
    }

    public static double intensity(ServerLevel l, Vec3 p) {
        NukeData d = NukeData.get(l);
        if (d.zones.isEmpty() && d.clouds.isEmpty()) return 0;
        return zoneIntensity(l, d, p) + cloudIntensity(l, d, p);
    }

    public static void contaminate(ServerLevel l, int x, int z, RandomSource rnd, int fireOneIn) {
        int ty = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        BlockPos tp = new BlockPos(x, ty, z);
        if (l.getBlockState(tp).is(BlockTags.LEAVES) && rnd.nextFloat() < 0.3F)
            l.setBlock(tp, Blocks.AIR.defaultBlockState(), 2 | 16);
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        BlockPos p = new BlockPos(x, y, z);
        BlockState s = l.getBlockState(p);
        if (s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)) {
            l.setBlock(p, ModBlocks.RADIOACTIVE_SOIL.get().defaultBlockState(), 2 | 16);
            BlockPos up = p.above();
            BlockState us = l.getBlockState(up);
            if (!us.isAir() && us.getCollisionShape(l, up).isEmpty() && us.getFluidState().isEmpty())
                l.setBlock(up, Blocks.AIR.defaultBlockState(), 2 | 16);
            if (fireOneIn > 0 && rnd.nextInt(fireOneIn) == 0 && l.getBlockState(up).isAir())
                l.setBlock(up, Blocks.FIRE.defaultBlockState(), 3);
        }
    }

    public static void tick(ServerLevel l) {
        NukeData d = NukeData.get(l);
        if (d.zones.isEmpty() && d.clouds.isEmpty()) return;
        long now = l.getGameTime();
        RandomSource rnd = l.getRandom();
        boolean dirty = !d.clouds.isEmpty() && now % 200 == 0;
        if (d.zones.removeIf(z -> now - z.start >= zoneLife())) dirty = true;
        for (Iterator<NukeData.Cloud> it = d.clouds.iterator(); it.hasNext();) {
            NukeData.Cloud c = it.next();
            long age = now - c.start;
            if (age >= cloudLife()) { it.remove(); dirty = true; continue; }
            c.x += c.wx; c.z += c.wz;
            if (age > 0 && age % 24000 == 0) {
                double sp = Math.hypot(c.wx, c.wz), a = Math.atan2(c.wz, c.wx) + (rnd.nextDouble() - 0.5) * 0.9;
                c.wx = Math.cos(a) * sp; c.wz = Math.sin(a) * sp; dirty = true;
            }
            double rc = cloudRadius(c, now), dens = 0.6 * (1 - (double) age / cloudLife());
            if (now % 5 == 0)
                for (int i = 0; i < 24; i++) {
                    if (rnd.nextDouble() > dens) continue;
                    double a = rnd.nextDouble() * 6.2832, r = rc * Math.sqrt(rnd.nextDouble());
                    int x = (int) (c.x + Math.cos(a) * r), z = (int) (c.z + Math.sin(a) * r);
                    if (l.hasChunkAt(new BlockPos(x, 64, z))) contaminate(l, x, z, rnd, 0);
                }
            if (now % 4 == 0)
                for (ServerPlayer p : l.players()) {
                    double pd = Math.hypot(p.getX() - c.x, p.getZ() - c.z);
                    if (pd > rc + 90) continue;
                    for (int k = 0; k < 14; k++) {
                        double a = rnd.nextDouble() * 6.2832, r = Math.sqrt(rnd.nextDouble()) * 60;
                        double x = p.getX() + Math.cos(a) * r, z = p.getZ() + Math.sin(a) * r;
                        if (Math.hypot(x - c.x, z - c.z) > rc) continue;
                        double y = Math.min(l.getMaxBuildHeight() - 4, p.getY() + 28 + rnd.nextDouble() * 18);
                        l.sendParticles(p, ParticleTypes.LARGE_SMOKE, true, x, y, z, 1, 3, 1, 3, 0.01);
                    }
                    if (pd < rc && l.canSeeSky(p.blockPosition()))
                        l.sendParticles(p, ParticleTypes.ASH, true, p.getX(), p.getY() + 4, p.getZ(), 8, 9, 4, 9, 0.02);
                }
        }
        if (dirty) d.setDirty();
        if (now % 20 == 0)
            for (ServerPlayer p : l.players()) {
                double i = zoneIntensity(l, d, p.position()) + cloudIntensity(l, d, p.position());
                if (i < 0.3) continue;
                int amp = i > 6 ? 2 : i > 3 ? 1 : 0;
                p.addEffect(new MobEffectInstance(ModEffects.RADIATION.get(), 100, amp, false, true, true));
            }
        if (now % 100 == 0)
            for (Entity e : l.getAllEntities()) {
                if (!(e instanceof LivingEntity le) || e instanceof Player) continue;
                double i = zoneIntensity(l, d, e.position()) + cloudIntensity(l, d, e.position());
                if (i >= 1.0) le.addEffect(new MobEffectInstance(ModEffects.RADIATION.get(), 220, i > 5 ? 1 : 0));
            }
    }
}
