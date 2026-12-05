package com.example.nuclearmod;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

/** One detonation: crater (spread over many ticks), shockwave, mushroom cloud and fallout. */
public class Blast {
    final ServerLevel level;
    final BlockPos c;
    final int R;
    final long[] order;
    final RandomSource rnd;
    final int falloutTotal;
    int idx = 0, age = 0, falloutDone = 0;
    boolean craterDone = false;

    Blast(ServerLevel level, BlockPos c, int radius) {
        this.level = level;
        this.c = c;
        this.R = radius;
        this.rnd = level.getRandom();
        this.falloutTotal = (int) (11.8 * R * R * NukeConfig.FALLOUT_DENSITY.get());
        this.order = buildOrder();
        // radiation zone and drifting cloud are saved with the world
        NukeData d = NukeData.get(level);
        long now = level.getGameTime();
        double wa = rnd.nextDouble() * Math.PI * 2;
        d.zones.add(new NukeData.Zone(c.getX() + 0.5, c.getZ() + 0.5, R, now));
        d.clouds.add(new NukeData.Cloud(c.getX() + 0.5, c.getZ() + 0.5, Math.cos(wa) * 0.03, Math.sin(wa) * 0.03, R, now));
        d.setDirty();
        initialBlast();
    }

    private long[] buildOrder() {
        int ys = (int) Math.ceil(R / 1.4);
        long r2 = (long) R * R;
        int n = 0;
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -ys; y <= ys; y++) {
            double e = x * x + z * z + (y * 1.4) * (y * 1.4);
            if (e <= r2) n++;
        }
        long[] arr = new long[n];
        int i = 0;
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -ys; y <= ys; y++) {
            double e = x * x + z * z + (y * 1.4) * (y * 1.4);
            if (e > r2) continue;
            long packed = (x + 128) | ((long) (y + 128) << 8) | ((long) (z + 128) << 16);
            arr[i++] = ((long) (e * 16) << 32) | packed;
        }
        Arrays.sort(arr);
        return arr;
    }

    private void initialBlast() {
        Vec3 cv = Vec3.atCenterOf(c);
        double reach = R * 2.0;
        level.playSound(null, c, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 40.0F, 0.4F);
        level.playSound(null, c, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 60.0F, 0.5F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c).inflate(reach))) {
            double d = e.position().distanceTo(cv);
            if (d > reach) continue;
            double f = 1 - d / reach;
            e.hurt(level.damageSources().explosion(null, null), (float) (300 * f * f));
            if (d < R * 1.5) e.setSecondsOnFire(15);
            Vec3 dir = e.position().subtract(cv).normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(dir.scale(3 * f).add(0, 1.2 * f, 0)));
            e.hurtMarked = true;
            e.addEffect(new MobEffectInstance(ModEffects.RADIATION.get(), 1200, d < R ? 2 : 1));
        }
        for (YukiEntity y : level.getEntitiesOfClass(YukiEntity.class, new AABB(c).inflate(R * 6.0))) y.onNuke();
        for (ServerPlayer pl : level.players()) {
            double d = pl.position().distanceTo(cv);
            if (d > R * 10) continue;
            float f = (float) Math.min(1.0, 1.3 - d / (R * 10));
            NukeNet.CH.send(PacketDistributor.PLAYER.with(() -> pl), new BlastFxPacket(f, d < R * 7));
        }
    }

    boolean tick() {
        age++;
        mushroom();
        shock();
        if (!craterDone) {
            int budget = NukeConfig.BLOCKS_PER_TICK.get(), iter = 0, cap = budget * 3;
            while (idx < order.length && budget > 0 && iter < cap) {
                iter++;
                long k = order[idx++];
                double e = (k >>> 32) / 16.0;
                int x = (int) (k & 255) - 128, y = (int) ((k >> 8) & 255) - 128, z = (int) ((k >> 16) & 255) - 128;
                BlockPos p = c.offset(x, y, z);
                if (!level.hasChunkAt(p)) continue;
                BlockState s = level.getBlockState(p);
                if (s.isAir() || s.getDestroySpeed(level, p) < 0) continue;
                if (Math.sqrt(e) / R > 0.82 && rnd.nextFloat() < 0.35F) {
                    if (s.isSolidRender(level, p) && rnd.nextFloat() < 0.3F)
                        level.setBlock(p, Blocks.BLACKSTONE.defaultBlockState(), 2 | 16);
                    continue;
                }
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                budget--;
            }
            if (idx >= order.length) craterDone = true;
        } else if (falloutDone < falloutTotal) {
            int n = Math.min(NukeConfig.BLOCKS_PER_TICK.get() / 8 + 50, falloutTotal - falloutDone);
            for (int i = 0; i < n; i++) placeFallout();
            falloutDone += n;
        }
        return craterDone && falloutDone >= falloutTotal && age > 260 && age * 2.5 > R * 3.5 + 6;
    }

    private void placeFallout() {
        double a = rnd.nextDouble() * Math.PI * 2, r = R * (0.5 + 1.5 * rnd.nextDouble());
        int x = c.getX() + (int) (Math.cos(a) * r), z = c.getZ() + (int) (Math.sin(a) * r);
        if (!level.hasChunkAt(new BlockPos(x, c.getY(), z))) return;
        CloudManager.contaminate(level, x, z, rnd, 14);
    }

    private static boolean fragile(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.DOORS) || s.is(BlockTags.TRAPDOORS)
                || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.CROPS) || s.is(BlockTags.IMPERMEABLE) || s.is(BlockTags.BANNERS)
                || s.getSoundType() == SoundType.GLASS || s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.LANTERN);
    }

    /** Expanding ring that smashes glass, doors, leaves and flowers far beyond the crater. */
    private void shock() {
        if (!NukeConfig.SHOCKWAVE.get()) return;
        double max = R * 3.5, rw = age * 2.5;
        if (rw < R || rw > max + 3) return;
        double lo = Math.max(R, rw - 3), p = Math.max(0, 1.0 - rw / max) * 1.4;
        int broken = 0;
        for (int i = 0; i < 500 && broken < 120; i++) {
            double a = rnd.nextDouble() * 6.2832, r = lo + rnd.nextDouble() * (rw - lo + 0.01);
            int x = c.getX() + (int) (Math.cos(a) * r), z = c.getZ() + (int) (Math.sin(a) * r);
            if (!level.hasChunkAt(new BlockPos(x, c.getY(), z))) continue;
            int sy = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            for (int y = sy - 1; y >= sy - 5 && y > level.getMinBuildHeight(); y--) {
                BlockPos bp = new BlockPos(x, y, z);
                BlockState s = level.getBlockState(bp);
                if (!fragile(s) || rnd.nextDouble() >= p) continue;
                level.setBlock(bp, Blocks.AIR.defaultBlockState(), s.is(BlockTags.LEAVES) ? 2 | 16 : 3);
                broken++;
                if (rnd.nextInt(12) == 0) level.playSound(null, bp, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 2.0F, 0.8F);
            }
        }
    }

    private void fx(ParticleOptions o, double x, double y, double z, int n, double dx, double dy, double dz, double sp) {
        for (ServerPlayer pl : level.players()) level.sendParticles(pl, o, true, x, y, z, n, dx, dy, dz, sp);
    }

    private void mushroom() {
        if (age > 260) return;
        double cx = c.getX() + 0.5, cy = c.getY() + 1, cz = c.getZ() + 0.5;
        double topY = Math.min(age * 0.9, R * 1.5), sr = Math.max(2, R * 0.09);
        if (age == 1) {
            fx(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 6, R * 0.15, 2, R * 0.15, 0);
            fx(ParticleTypes.FLASH, cx, cy + 5, cz, 3, 1, 1, 1, 0);
        }
        if (age <= 50) fx(ParticleTypes.FLAME, cx, cy + 2, cz, 40, R * 0.25, 2, R * 0.25, 0.15);
        for (int i = 0; i < 10; i++) {
            double y = cy + rnd.nextDouble() * topY, a = rnd.nextDouble() * 6.283, r = rnd.nextDouble() * sr;
            fx(ParticleTypes.LARGE_SMOKE, cx + Math.cos(a) * r, y, cz + Math.sin(a) * r, 1, 0.3, 0.3, 0.3, 0.02);
            if (i % 3 == 0) fx(ParticleTypes.FLAME, cx + Math.cos(a) * r, y, cz + Math.sin(a) * r, 1, 0.2, 0.2, 0.2, 0.02);
        }
        if (age > 20) {
            double capR = R * 0.5 * Math.min(1.0, age / 120.0);
            for (int i = 0; i < 24; i++) {
                double a = rnd.nextDouble() * 6.283, rr = capR * (0.6 + 0.4 * rnd.nextDouble());
                double yy = cy + topY + (rnd.nextDouble() - 0.5) * R * 0.2;
                fx(i % 4 == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                        cx + Math.cos(a) * rr, yy, cz + Math.sin(a) * rr, 1, 0.4, 0.4, 0.4, 0.02);
            }
        }
    }
}
