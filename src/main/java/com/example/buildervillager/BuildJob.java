package com.example.buildervillager;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworkExplosionComponent;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Одна стройка: слои появляются снизу вверх за 4 секунды. */
final class BuildJob {
    static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
    private static final int DURATION = 80;

    final ServerWorld world;
    final VillagerEntity villager;
    final Map<BlockPos, BlockState> target;
    boolean tipped;

    private final UUID playerId;
    private final float yaw;
    private final Map<BlockPos, String> signs;
    private final BlockPos gearChest;
    private final List<List<BlockPos>> layers;
    /** Блоки, реально поставленные этой стройкой. */
    private final List<BlockPos> placed = new ArrayList<>();
    private int age;
    private int nextLayer;

    BuildJob(ServerWorld world, UUID playerId, VillagerEntity villager, Direction facing,
             Map<BlockPos, BlockState> target, Map<BlockPos, String> signs, BlockPos gearChest) {
        this.world = world;
        this.playerId = playerId;
        this.villager = villager;
        this.target = target;
        this.signs = signs;
        this.gearChest = gearChest;
        this.yaw = switch (facing) {
            case WEST -> 90.0F;
            case NORTH -> 180.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
        };
        TreeMap<Integer, List<BlockPos>> byHeight = new TreeMap<>();
        target.forEach((pos, state) -> {
            if (!state.isAir()) byHeight.computeIfAbsent(pos.getY(), y -> new ArrayList<>()).add(pos);
        });
        this.layers = new ArrayList<>(byHeight.values());
    }

    /** @return true, когда стройка завершена. */
    boolean tick() {
        age++;
        int due = Math.min(layers.size(), (age * layers.size() + DURATION - 1) / DURATION);
        while (nextLayer < due) place(layers.get(nextLayer++));

        if (!villager.isRemoved()) {
            villager.setYaw(yaw);
            villager.setHeadYaw(yaw);
            villager.setBodyYaw(yaw);
            // Кивки вместе со взмахом руки: у модели жителя сам взмах почти не виден.
            villager.setPitch(age % 8 < 4 ? 25.0F : -5.0F);
            if (age % 8 == 0) villager.swingHand(Hand.MAIN_HAND);
        }
        if (age < DURATION) return false;
        finish();
        return true;
    }

    private void place(List<BlockPos> layer) {
        // Сначала полные блоки, потом декор.
        for (boolean solid : new boolean[]{true, false}) {
            for (BlockPos pos : layer) {
                BlockState state = target.get(pos);
                // Чужой сундук, поставленный во время стройки, не трогаем.
                if (state.isOpaqueFullCube() == solid && world.getBlockEntity(pos) == null
                        && world.getBlockState(pos).getHardness(world, pos) >= 0) {
                    world.setBlockState(pos, state, FLAGS);
                    placed.add(pos);
                }
            }
        }
        BlockPos sample = layer.get(world.getRandom().nextInt(layer.size()));
        BlockState state = target.get(sample);
        world.playSound(null, sample, state.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 0.9F);
        for (int i = 0; i < layer.size(); i += Math.max(1, layer.size() / 12)) {
            BlockPos pos = layer.get(i);
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, target.get(pos)),
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.05);
        }
    }

    void finish() {
        while (nextLayer < layers.size()) place(layers.get(nextLayer++));

        // Соединяем стеклянные панели, заборы и ступени.
        for (BlockPos pos : placed) {
            BlockState current = world.getBlockState(pos);
            Block block = current.getBlock();
            if (block instanceof PaneBlock || block instanceof FenceBlock || block instanceof StairsBlock) {
                world.setBlockState(pos, Block.postProcessState(current, world, pos), FLAGS);
            }
        }
        for (BlockPos pos : placed) {
            BlockEntity entity = world.getBlockEntity(pos);
            if (entity instanceof SignBlockEntity sign && signs.containsKey(pos)) {
                sign.setText(new SignText().withMessage(1, Text.literal(signs.get(pos))), true);
                sign.markDirty();
            }
            if (entity instanceof ChestBlockEntity chest && pos.equals(gearChest)) {
                GearChest.fill(world, chest);
            }
        }

        if (!villager.isRemoved()) {
            BuilderManager.poof(world, villager);
            villager.discard();
        }
        BlockPos center = center();
        world.playSound(null, center, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 0.8F, 1.2F);
        world.playSound(null, center, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (tipped) celebrate(center);

        ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(playerId);
        if (player != null) {
            player.sendMessage(Text.translatable(tipped
                    ? "message.buildervillager.built_tip" : "message.buildervillager.built"), true);
        }
    }

    /** Центр постройки на уровне над самым верхним блоком. */
    private BlockPos center() {
        int minX = target.keySet().stream().mapToInt(BlockPos::getX).min().orElse(0);
        int maxX = target.keySet().stream().mapToInt(BlockPos::getX).max().orElse(0);
        int minZ = target.keySet().stream().mapToInt(BlockPos::getZ).min().orElse(0);
        int maxZ = target.keySet().stream().mapToInt(BlockPos::getZ).max().orElse(0);
        int top = layers.get(layers.size() - 1).get(0).getY();
        return new BlockPos((minX + maxX) / 2, top + 2, (minZ + maxZ) / 2);
    }

    private void celebrate(BlockPos center) {
        world.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.EMERALD)),
                center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 120, 2.0, 1.0, 2.0, 0.2);
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 80, 4.0, 1.5, 4.0, 0.0);
        for (int[] offset : new int[][]{{0, 0}, {4, 4}, {-4, 4}, {4, -4}, {-4, -4}}) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            rocket.set(DataComponentTypes.FIREWORKS, new FireworksComponent(1, List.of(
                    new FireworkExplosionComponent(FireworkExplosionComponent.Type.LARGE_BALL,
                            IntList.of(0x17DD62, 0xFFD700), IntList.of(0xFFFFFF), true, true))));
            world.spawnEntity(new FireworkRocketEntity(world,
                    center.getX() + 0.5 + offset[0], center.getY(), center.getZ() + 0.5 + offset[1], rocket));
        }
    }
}
