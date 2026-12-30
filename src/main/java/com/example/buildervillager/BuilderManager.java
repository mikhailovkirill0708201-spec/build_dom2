package com.example.buildervillager;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.village.VillagerProfession;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BuilderManager {
    private static final String TAG = "buildervillager";
    private static final String OWNER = "bv_owner_";

    /** Владелец -> его единственный действующий строитель. */
    private static final Map<String, UUID> ACTIVE = new HashMap<>();
    private static final List<Entity> STALE = new ArrayList<>();

    private static final String BUSY = "bv_busy";
    /** Идущие стройки. */
    private static final List<BuildJob> JOBS = new ArrayList<>();

    private BuilderManager() {
    }

    public static boolean isBuilder(Entity entity) {
        return entity instanceof VillagerEntity && entity.getCommandTags().contains(TAG);
    }

    public static boolean isOwner(ServerPlayerEntity player, Entity entity) {
        return entity.getCommandTags().contains(ownerTag(player));
    }

    private static String ownerTag(ServerPlayerEntity player) {
        return OWNER + player.getUuidAsString();
    }

    public static boolean isBusy(Entity entity) {
        return JOBS.stream().anyMatch(job -> job.villager.getUuid().equals(entity.getUuid()));
    }

    static void onLoad(Entity entity) {
        if (!isBuilder(entity)) return;
        // Строитель, оставшийся после прерванной стройки.
        if (entity.getCommandTags().contains(BUSY) && !isBusy(entity)) {
            STALE.add(entity);
            return;
        }
        for (String tag : entity.getCommandTags()) {
            if (tag.startsWith(OWNER)) {
                UUID current = ACTIVE.putIfAbsent(tag, entity.getUuid());
                if (current != null && !current.equals(entity.getUuid())) STALE.add(entity);
            }
        }
    }

    static void tick() {
        JOBS.removeIf(BuildJob::tick);
        if (STALE.isEmpty()) return;
        STALE.forEach(Entity::discard);
        STALE.clear();
    }

    static void finishAll() {
        JOBS.forEach(BuildJob::finish);
        JOBS.clear();
    }

    static void clear() {
        JOBS.clear();
        ACTIVE.clear();
        STALE.clear();
    }

    static void summon(ServerPlayerEntity player) {
        if (player.isSpectator() || !player.canModifyBlocks()) return;
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        Direction facing = player.getHorizontalFacing();
        BlockPos pos = findGround(world, player.getBlockPos().offset(facing, 2));
        if (pos == null) {
            player.sendMessage(Text.translatable("message.buildervillager.nospace"), true);
            return;
        }

        String owner = ownerTag(player);
        if (JOBS.stream().anyMatch(job -> job.villager.getCommandTags().contains(owner))) {
            player.sendMessage(Text.translatable("message.buildervillager.busy"), true);
            return;
        }
        for (ServerWorld w : world.getServer().getWorlds()) {
            for (VillagerEntity old : w.getEntitiesByType(EntityType.VILLAGER,
                    v -> v.getCommandTags().contains(owner))) {
                poof(w, old);
                old.discard();
            }
        }

        VillagerEntity villager = EntityType.VILLAGER.create(world, SpawnReason.COMMAND);
        if (villager == null) return;
        float yaw = player.getYaw() + 180.0F;
        villager.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
        villager.setHeadYaw(yaw);
        villager.setBodyYaw(yaw);
        villager.setVillagerData(villager.getVillagerData()
                .withProfession(Registries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.MASON)));
        villager.setCustomName(Text.literal("§6Строитель"));
        villager.setCustomNameVisible(true);
        villager.setAiDisabled(true);
        villager.setInvulnerable(true);
        villager.setPersistent();
        villager.addCommandTag(TAG);
        villager.addCommandTag(owner);

        ACTIVE.put(owner, villager.getUuid());
        world.spawnEntity(villager);
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                villager.getX(), villager.getY() + 1.0, villager.getZ(), 30, 0.5, 0.8, 0.5, 0.0);
        world.playSound(null, pos, SoundEvents.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1.0F, 1.0F);
    }

    static void choose(ServerPlayerEntity player, int entityId, int choice, boolean tip) {
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        Entity entity = world.getEntityById(entityId);
        // Сервер не доверяет клиенту: проверяем житель, владельца и дистанцию.
        if (entity == null || !entity.isAlive() || !isBuilder(entity) || !isOwner(player, entity)
                || isBusy(entity)
                || player.squaredDistanceTo(entity) > 64.0
                || player.isSpectator() || !player.canModifyBlocks()) {
            return;
        }
        if (choice == -1) {
            poof(world, entity);
            entity.discard();
            return;
        }
        House[] houses = House.values();
        if (choice < 0 || choice >= houses.length) return;

        BuildJob job = HouseBuilder.prepare(world, player, (VillagerEntity) entity,
                player.getHorizontalFacing(), houses[choice], JOBS);
        if (job == null) return;
        if (tip) job.tipped = takeEmeralds(player) > 0;
        entity.addCommandTag(BUSY);
        JOBS.add(job);
    }

    /** Забирает 5-16 изумрудов (или сколько есть). Возвращает забранное количество. */
    private static int takeEmeralds(ServerPlayerEntity player) {
        int wanted = 5 + player.getRandom().nextInt(12);
        int taken = 0;
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size() && taken < wanted; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isOf(Items.EMERALD)) {
                int amount = Math.min(stack.getCount(), wanted - taken);
                stack.decrement(amount);
                taken += amount;
            }
        }
        return taken;
    }

    static void poof(ServerWorld world, Entity entity) {
        world.spawnParticles(ParticleTypes.POOF,
                entity.getX(), entity.getY() + 1.0, entity.getZ(), 40, 0.5, 0.8, 0.5, 0.05);
    }

    private static BlockPos findGround(ServerWorld world, BlockPos start) {
        for (int dy = 2; dy >= -4; dy--) {
            BlockPos pos = start.up(dy);
            if (world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                    && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                    && !world.getBlockState(pos.down()).getCollisionShape(world, pos.down()).isEmpty()) {
                return pos;
            }
        }
        return null;
    }
}
