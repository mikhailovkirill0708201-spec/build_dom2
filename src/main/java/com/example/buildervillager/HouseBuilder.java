package com.example.buildervillager;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Переносит чертёж в мир с поворотом (фасад смотрит на игрока), проверяет место и готовит стройку. */
public final class HouseBuilder {
    private HouseBuilder() {
    }

    static BuildJob prepare(ServerWorld world, ServerPlayerEntity player, VillagerEntity villager,
                            Direction facing, House house, List<BuildJob> running) {
        House.Blueprint plan = house.blueprint();
        BlockRotation rotation = switch (facing) {
            case WEST -> BlockRotation.CLOCKWISE_90;
            case NORTH -> BlockRotation.CLOCKWISE_180;
            case EAST -> BlockRotation.COUNTERCLOCKWISE_90;
            default -> BlockRotation.NONE;
        };
        BlockPos start = villager.getBlockPos();
        int minZ = plan.blocks().keySet().stream().mapToInt(BlockPos::getZ).min().orElse(0);
        // Постройка начинается на блок дальше жителя, чтобы он не оказался внутри.
        BlockPos origin = start.offset(facing, 1 - minZ);

        Map<BlockPos, BlockState> target = new LinkedHashMap<>();
        plan.blocks().forEach((local, state) ->
                target.put(toWorld(local, house, origin, rotation), state.rotate(rotation)));

        for (BlockPos pos : target.keySet()) {
            if (world.isOutOfHeightLimit(pos)) {
                player.sendMessage(Text.translatable("message.buildervillager.height"), false);
                return null;
            }
            if (world.getBlockEntity(pos) != null || world.getBlockState(pos).getHardness(world, pos) < 0) {
                player.sendMessage(Text.translatable("message.buildervillager.blocked"), false);
                return null;
            }
        }
        for (BuildJob job : running) {
            if (job.world == world && !Collections.disjoint(job.target.keySet(), target.keySet())) {
                player.sendMessage(Text.translatable("message.buildervillager.busy"), false);
                return null;
            }
        }

        Map<BlockPos, String> signs = new HashMap<>();
        plan.signs().forEach((local, text) -> signs.put(toWorld(local, house, origin, rotation), text));
        BlockPos gearChest = plan.gearChest() == null ? null
                : toWorld(plan.gearChest(), house, origin, rotation);

        // Если игрок стоит внутри будущей постройки, отодвигаем его наружу.
        BlockPos feet = player.getBlockPos();
        if (target.keySet().stream().anyMatch(p -> p.getX() == feet.getX() && p.getZ() == feet.getZ())) {
            BlockPos safe = start.offset(facing, -2);
            player.requestTeleport(safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5);
        }

        // Расчистка сразу, чтобы дом рос снизу вверх на чистом месте.
        target.forEach((pos, state) -> {
            if (state.isAir() && world.getBlockEntity(pos) == null) {
                world.setBlockState(pos, state, BuildJob.FLAGS);
            }
        });

        // Опора под самым нижним слоем, чтобы дом не висел над склоном или водой.
        Map<BlockPos, Integer> lowest = new HashMap<>();
        target.forEach((pos, state) -> {
            if (!state.isAir()) lowest.merge(new BlockPos(pos.getX(), 0, pos.getZ()), pos.getY(), Math::min);
        });
        lowest.forEach((column, y) -> {
            if (y >= start.getY()) return;
            for (int i = 1; i <= 5; i++) {
                BlockPos below = new BlockPos(column.getX(), y - i, column.getZ());
                if (!world.getBlockState(below).isReplaceable()) break;
                world.setBlockState(below, Blocks.COBBLESTONE.getDefaultState(), BuildJob.FLAGS);
            }
        });

        return new BuildJob(world, player.getUuid(), villager, facing, target, signs, gearChest);
    }

    private static BlockPos toWorld(BlockPos local, House house, BlockPos origin, BlockRotation rotation) {
        BlockPos offset = new BlockPos(local.getX() - house.width / 2, local.getY(), local.getZ());
        return origin.add(offset.rotate(rotation));
    }
}
