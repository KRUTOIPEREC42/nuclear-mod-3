package com.example.nuclearmod;

import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Yuki: a cute companion. Befriend her with sweets, hug her, dance, change her hair with dye. */
public class YukiEntity extends TamableAnimal {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(YukiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DANCE = SynchedEntityData.defineId(YukiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WAVE = SynchedEntityData.defineId(YukiEntity.class, EntityDataSerializers.INT);
    private int hugCd, chatCd, giftCd, scared;
    private boolean hot;

    public YukiEntity(EntityType<? extends YukiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1, 8F, 2F, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
        entityData.define(DANCE, 0);
        entityData.define(WAVE, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("Variant", getVariant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(VARIANT, t.getInt("Variant"));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor w, DifficultyInstance d, MobSpawnType r, @Nullable SpawnGroupData g, @Nullable CompoundTag tag) {
        entityData.set(VARIANT, random.nextInt(variants()));
        setPersistenceRequired();
        return super.finalizeSpawn(w, d, r, g, tag);
    }

    public int getVariant() { return entityData.get(VARIANT); }
    public boolean isDancing() { return entityData.get(DANCE) > 0; }
    public boolean isWaving() { return entityData.get(WAVE) > 0; }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }

    @Override
    public boolean isFood(ItemStack s) { return false; }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PLAYER_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }

    protected void say(Player p, String key) {
        p.displayClientMessage(Component.translatable("message.nuclearmod." + id() + "." + key + "." + (1 + random.nextInt(2))), false);
    }

    protected void particles(net.minecraft.core.particles.ParticleOptions o, int n) {
        if (level() instanceof ServerLevel sl) sl.sendParticles(o, getX(), getY() + 1.3, getZ(), n, 0.4, 0.4, 0.4, 0.02);
    }

    private static boolean isTreat(ItemStack s) {
        return s.is(Items.COOKIE) || s.is(Items.PUMPKIN_PIE) || s.is(Items.SWEET_BERRIES) || s.is(Items.HONEY_BOTTLE)
                || s.is(Items.GOLDEN_APPLE) || s.is(Items.CAKE);
    }

    protected int dyeVariant(ItemStack s) {
        if (s.is(Items.PINK_DYE)) return 0;
        if (s.is(Items.LIGHT_BLUE_DYE)) return 1;
        if (s.is(Items.WHITE_DYE) || s.is(Items.LIGHT_GRAY_DYE)) return 2;
        if (s.is(Items.BROWN_DYE)) return 3;
        return -1;
    }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        boolean client = level().isClientSide;
        if (!isTame()) {
            if (!isTreat(s)) return InteractionResult.PASS;
            if (!client) {
                if (!p.getAbilities().instabuild) s.shrink(1);
                if (random.nextInt(3) == 0) {
                    tame(p);
                    level().broadcastEntityEvent(this, (byte) 7);
                    say(p, "tame");
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                    say(p, "shy");
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (!isOwnedBy(p)) return InteractionResult.PASS;
        if (!client) {
            int dv = dyeVariant(s);
            if (s.is(ModItems.ANTI_RAD_PILLS.get())) {
                removeEffect(ModEffects.RADIATION.get());
                heal(6.0F);
                if (!p.getAbilities().instabuild) s.shrink(1);
                particles(ParticleTypes.HEART, 5);
                say(p, "pills");
            } else if (dv >= 0) {
                entityData.set(VARIANT, dv);
                if (!p.getAbilities().instabuild) s.shrink(1);
                particles(ParticleTypes.HAPPY_VILLAGER, 10);
                say(p, "dye");
            } else if (s.getItem() instanceof RecordItem) {
                entityData.set(DANCE, 200);
                setOrderedToSit(false);
                setInSittingPose(false);
                say(p, "dance");
            } else if (isTreat(s)) {
                heal(6.0F);
                if (!p.getAbilities().instabuild) s.shrink(1);
                particles(ParticleTypes.HEART, 5);
                say(p, "treat");
                if (giftCd == 0 && random.nextInt(3) == 0) gift(p);
            } else if (p.isShiftKeyDown()) {
                hug(p);
            } else {
                boolean sit = !isOrderedToSit();
                setOrderedToSit(sit);
                setInSittingPose(sit);
                getNavigation().stop();
                setTarget(null);
                say(p, sit ? "sit" : "stand");
            }
        }
        return InteractionResult.sidedSuccess(client);
    }

    private void hug(Player p) {
        if (hugCd > 0) { say(p, "hugcd"); return; }
        hugCd = 600;
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0));
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0));
        entityData.set(WAVE, 30);
        particles(ParticleTypes.HEART, 8);
        say(p, "hug");
    }

    private void gift(Player p) {
        giftCd = 6000;
        spawnAtLocation(giftItem());
        particles(ParticleTypes.HAPPY_VILLAGER, 12);
        say(p, "gift");
    }

    protected ItemStack giftItem() {
        Item[] pool = {Items.DANDELION, Items.POPPY, Items.AZURE_BLUET, Items.CORNFLOWER, Items.LILY_OF_THE_VALLEY, Items.COOKIE, Items.SWEET_BERRIES, Items.BREAD};
        return random.nextInt(12) == 0 ? new ItemStack(Items.EMERALD) : new ItemStack(pool[random.nextInt(pool.length)], 1 + random.nextInt(2));
    }

    protected String id() { return "yuki"; }
    public int variants() { return 4; }
    public String texName() { return id(); }

    /** Called when a bomb goes off nearby. */
    public void onNuke() {
        scared = 200;
        setInSittingPose(true);
        if (getOwner() instanceof Player p && distanceTo(p) < 96) say(p, "scared");
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (hugCd > 0) hugCd--;
        if (chatCd > 0) chatCd--;
        if (giftCd > 0) giftCd--;
        int dn = entityData.get(DANCE);
        if (dn > 0) {
            entityData.set(DANCE, dn - 1);
            getNavigation().stop();
            if (tickCount % 8 == 0 && level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + 2.1, getZ(), 1, 0.4, 0.2, 0.4, 1);
            if (onGround() && tickCount % 24 == 0) setDeltaMovement(getDeltaMovement().add(0, 0.28, 0));
        }
        int w = entityData.get(WAVE);
        if (w > 0) entityData.set(WAVE, w - 1);
        else if (dn == 0 && !isInSittingPose() && random.nextInt(900) == 0) entityData.set(WAVE, 40);
        if (scared > 0 && --scared == 0 && !isOrderedToSit()) setInSittingPose(false);
        if (tickCount % 100 == 0 && getOwner() instanceof Player o && distanceTo(o) < 24) {
            double r = BlastManager.radiationAt(level(), o.position());
            if (r > 1.5 && !hot && chatCd == 0) { hot = true; chatCd = 300; say(o, "radiation"); }
            else if (r < 0.3 && hot) { hot = false; say(o, "safe"); }
            if (giftCd == 0 && random.nextInt(8) == 0) gift(o);
        }
    }

    /** Facts about the situation, sent to the AI with every message. */
    public String stateJson(Player p) {
        double rad = BlastManager.radiationAt(level(), p.position());
        int mobs = level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, getBoundingBox().inflate(16)).size();
        return String.format(java.util.Locale.ROOT,
                "{\"owner_health\":%.0f,\"owner_hunger\":%d,\"radiation_level\":%.1f,\"yuki_health\":%.0f,\"hostile_mobs_near\":%d,\"is_day\":%b,\"raining\":%b,\"sitting\":%b,\"dancing\":%b,\"owner_is_creative\":%b}",
                p.getHealth(), p.getFoodData().getFoodLevel(), rad, getHealth(), mobs, level().isDay(), level().isRaining(), isInSittingPose(), isDancing(), p.isCreative());
    }

    /** Actions the AI is allowed to trigger. */
    public void runAction(String a, Player owner) {
        switch (a) {
            case "sit" -> { setOrderedToSit(true); setInSittingPose(true); getNavigation().stop(); }
            case "stand" -> { setOrderedToSit(false); setInSittingPose(false); }
            case "dance" -> { setOrderedToSit(false); setInSittingPose(false); entityData.set(DANCE, 160); }
            case "wave" -> entityData.set(WAVE, 40);
            case "hearts" -> particles(ParticleTypes.HEART, 8);
            case "hug" -> {
                if (owner != null && hugCd == 0) {
                    hugCd = 600;
                    owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0));
                    owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0));
                    entityData.set(WAVE, 30);
                    particles(ParticleTypes.HEART, 8);
                }
            }
            case "gift" -> { if (owner != null && giftCd == 0) gift(owner); }
            case "come" -> {
                if (owner != null) {
                    setOrderedToSit(false); setInSittingPose(false);
                    if (distanceTo(owner) > 20) teleportTo(owner.getX(), owner.getY(), owner.getZ());
                    else getNavigation().moveTo(owner, 1.2);
                }
            }
            case "attack" -> level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, getBoundingBox().inflate(16))
                    .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).ifPresent(this::setTarget);
            default -> { }
        }
    }
}
