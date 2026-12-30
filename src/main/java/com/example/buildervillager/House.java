package com.example.buildervillager;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.ChestType;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Чертежи домов. Локальные координаты: x - вдоль фасада, y=0 - уровень пола внутри
 * (сам пол на y=-1), z=0 - передняя стена с дверью, z растёт вглубь дома.
 */
public enum House {
    COZY(7, 7, 4),
    SINGLE(11, 9, 4),
    DOUBLE(13, 11, 9),
    STORAGE(11, 9, 4),
    ENCHANT(9, 9, 4),
    BUNKER(11, 13, 0),
    PRO(13, 11, 9);

    public final int width;
    private final int depth;
    private final int wallHeight;

    House(int width, int depth, int wallHeight) {
        this.width = width;
        this.depth = depth;
        this.wallHeight = wallHeight;
    }

    /** Блоки, надписи табличек и позиция сундука со снаряжением (может быть null). */
    public record Blueprint(Map<BlockPos, BlockState> blocks, Map<BlockPos, String> signs, BlockPos gearChest) {
    }

    public Blueprint blueprint() {
        Plan p = new Plan();
        // Сначала расчищаем объём постройки.
        switch (this) {
            case COZY -> p.fill(-1, 0, -1, width, wallHeight + width / 2, depth, Blocks.AIR);
            case SINGLE, DOUBLE -> p.fill(-1, 0, -2, width, wallHeight + width / 2, depth, Blocks.AIR);
            case STORAGE -> p.fill(-1, 0, -1, width, wallHeight + width / 2, depth, Blocks.AIR);
            case ENCHANT -> p.fill(0, 0, 0, width - 1, 5, depth - 1, Blocks.AIR);
            case BUNKER -> p.fill(0, 0, 0, width - 1, 1, depth - 1, Blocks.AIR);
            case PRO -> p.fill(0, 0, -1, width - 1, 11, depth - 1, Blocks.AIR);
        }
        switch (this) {
            case COZY -> cozy(p);
            case SINGLE -> single(p);
            case DOUBLE -> twoStorey(p);
            case STORAGE -> storage(p);
            case ENCHANT -> enchanting(p);
            case BUNKER -> bunker(p);
            case PRO -> mansion(p);
        }
        return new Blueprint(p.blocks, p.signs, p.gearChest);
    }

    private void storage(Plan p) {
        p.fill(0, -1, 0, 10, -1, 8, Blocks.STONE_BRICKS);
        p.walls(width, depth, 0, 3, Blocks.STONE_BRICKS);
        p.corners(width, depth, 0, 3, Blocks.SPRUCE_LOG);
        gables(p, Blocks.SPRUCE_PLANKS);
        roof(p, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, null);
        p.door(5, 0, 0, Blocks.SPRUCE_DOOR);
        for (int x : new int[]{2, 8}) p.fill(x, 1, 0, x, 2, 0, Blocks.GLASS_PANE);
        p.set(0, 2, 4, Blocks.GLASS_PANE);
        p.set(10, 2, 4, Blocks.GLASS_PANE);

        // Два яруса больших сундуков вдоль боковых стен, с табличками.
        String[] labels = {"Руды", "Камень", "Дерево", "Еда", "Мобы", "Инструменты", "Разное", "Редкое"};
        int label = 0;
        for (int y = 0; y <= 1; y++) {
            for (int z : new int[]{2, 5}) {
                p.doubleChest(1, y, z, Direction.EAST);
                p.sign(2, y, z, Direction.EAST, labels[label++]);
                p.doubleChest(9, y, z, Direction.WEST);
                p.sign(8, y, z, Direction.WEST, labels[label++]);
            }
        }
        for (int x = 2; x <= 7; x++) {
            Block oven = x <= 3 ? Blocks.FURNACE : x <= 5 ? Blocks.BLAST_FURNACE : Blocks.SMOKER;
            p.facing(x, 0, 7, oven, Direction.NORTH);
        }
        p.barrel(8, 0, 7);
        p.barrel(8, 1, 7);
        for (int y = 0; y <= 1; y++) {
            p.barrel(1, y, 1);
            p.barrel(9, y, 1);
        }
        p.facing(5, 0, 4, Blocks.ANVIL, Direction.EAST);
        for (int x : new int[]{3, 7}) {
            p.facing(x, 2, 1, Blocks.WALL_TORCH, Direction.SOUTH);
            p.facing(x, 2, 7, Blocks.WALL_TORCH, Direction.NORTH);
        }
    }

    private void enchanting(Plan p) {
        p.fill(0, -1, 0, 8, -1, 8, Blocks.STONE_BRICKS);
        for (int[] c : new int[][]{{0, 0}, {8, 0}, {0, 8}, {8, 8}, {0, 4}, {8, 4}, {4, 8}}) {
            p.fill(c[0], 0, c[1], c[0], 3, c[1], Blocks.QUARTZ_PILLAR);
        }
        p.fill(0, 4, 0, 8, 4, 8, Blocks.PURPUR_BLOCK);
        p.fill(2, 5, 2, 6, 5, 6, Blocks.PURPUR_SLAB);

        // Кольцо 5x5 без одного блока (вход): ровно 15 полок. Внутри кольца только воздух.
        for (int x = 2; x <= 6; x++) {
            for (int z = 2; z <= 6; z++) {
                boolean ring = x == 2 || x == 6 || z == 2 || z == 6;
                if (ring && !(x == 4 && z == 2)) p.set(x, 0, z, Blocks.BOOKSHELF);
            }
        }
        p.set(4, 0, 4, Blocks.ENCHANTING_TABLE);
        p.set(4, 0, 0, Blocks.PURPLE_CARPET);
        p.set(4, 0, 1, Blocks.PURPLE_CARPET);
        p.state(1, 0, 7, Blocks.GRINDSTONE.getDefaultState()
                .with(Properties.BLOCK_FACE, BlockFace.FLOOR)
                .with(Properties.HORIZONTAL_FACING, Direction.NORTH));
        p.facing(7, 0, 7, Blocks.CHEST, Direction.NORTH);
        for (int x : new int[]{2, 6}) {
            for (int z : new int[]{2, 6}) p.facing(x, 3, z, Blocks.LANTERN, null);
        }
    }

    private void bunker(Plan p) {
        // Обсидиановая оболочка, внутри облицовка из каменного кирпича.
        p.fill(0, -7, 0, 10, -2, 12, Blocks.OBSIDIAN);
        p.fill(1, -6, 1, 9, -3, 11, Blocks.STONE_BRICKS);
        p.fill(2, -5, 2, 8, -3, 10, Blocks.AIR);
        p.fill(0, -1, 0, 10, -1, 12, Blocks.STONE_BRICKS);
        // Шлюз и железная дверь с кнопками с обеих сторон.
        p.fill(2, -5, 4, 8, -3, 4, Blocks.STONE_BRICKS);
        p.door(5, -5, 4, Blocks.IRON_DOOR);
        p.button(4, -4, 3, Direction.NORTH);
        p.button(4, -4, 5, Direction.SOUTH);
        // Лестница и люк наверх.
        for (int y = -5; y <= -2; y++) p.facing(5, y, 2, Blocks.LADDER, Direction.SOUTH);
        p.state(5, -1, 2, Blocks.SPRUCE_TRAPDOOR.getDefaultState()
                .with(Properties.HORIZONTAL_FACING, Direction.SOUTH)
                .with(Properties.BLOCK_HALF, BlockHalf.TOP));

        p.bed(2, -5, 9, Blocks.RED_BED);
        p.bed(4, -5, 9, Blocks.RED_BED);
        p.set(8, -5, 5, Blocks.CRAFTING_TABLE);
        p.doubleChest(8, -5, 6, Direction.WEST);
        p.facing(8, -5, 9, Blocks.FURNACE, Direction.WEST);
        p.facing(8, -5, 10, Blocks.BLAST_FURNACE, Direction.WEST);
        p.facing(3, -3, 3, Blocks.LANTERN, null);
        for (int x : new int[]{3, 7}) {
            for (int z : new int[]{6, 9}) p.facing(x, -3, z, Blocks.LANTERN, null);
        }
        // Фонари по углам площадки.
        for (int x : new int[]{0, 10}) {
            for (int z : new int[]{0, 12}) p.set(x, 0, z, Blocks.LANTERN);
        }
    }

    private void mansion(Plan p) {
        p.fill(0, -1, 0, 12, -1, 10, Blocks.DEEPSLATE_BRICKS);
        p.fill(1, -1, 1, 11, -1, 9, Blocks.QUARTZ_BLOCK);
        p.fill(5, -1, -1, 7, -1, -1, Blocks.QUARTZ_BLOCK);
        p.walls(width, depth, 0, 8, Blocks.DEEPSLATE_BRICKS);
        p.walls(width, depth, 4, 4, Blocks.POLISHED_DEEPSLATE);
        p.fill(1, 4, 1, 11, 4, 9, Blocks.QUARTZ_BLOCK);
        p.fill(0, 9, 0, 12, 9, 10, Blocks.DEEPSLATE_TILES);
        p.walls(width, depth, 10, 10, Blocks.QUARTZ_SLAB);
        p.corners(width, depth, 0, 10, Blocks.QUARTZ_PILLAR);
        for (int x : new int[]{4, 8}) p.fill(x, 0, 0, x, 8, 0, Blocks.QUARTZ_PILLAR);
        for (int x : new int[]{3, 9}) {
            for (int z : new int[]{3, 7}) {
                p.set(x, 4, z, Blocks.SEA_LANTERN);
                p.set(x, 9, z, Blocks.SEA_LANTERN);
            }
        }
        for (int y : new int[]{1, 6}) {
            for (int x : new int[]{2, 9}) {
                p.fill(x, y, 0, x + 1, y + 1, 0, Blocks.GLASS);
                p.fill(x, y, 10, x + 1, y + 1, 10, Blocks.GLASS);
            }
            for (int x : new int[]{0, 12}) {
                p.fill(x, y, 3, x, y + 1, 4, Blocks.GLASS);
                p.fill(x, y, 6, x, y + 1, 7, Blocks.GLASS);
            }
        }
        p.fill(5, 5, 0, 7, 7, 0, Blocks.GLASS);

        p.door(6, 0, 0, Blocks.IRON_DOOR);
        p.button(7, 1, -1, Direction.NORTH);
        p.button(7, 1, 1, Direction.SOUTH);

        // Лестница на второй этаж.
        p.fill(11, 4, 3, 11, 4, 6, Blocks.AIR);
        for (int i = 0; i < 5; i++) p.facing(11, i, 3 + i, Blocks.QUARTZ_STAIRS, Direction.SOUTH);
        p.fill(10, 5, 3, 10, 5, 6, Blocks.NETHER_BRICK_FENCE);
        p.set(11, 5, 2, Blocks.NETHER_BRICK_FENCE);

        // Сундук со снаряжением у дальней стены.
        p.facing(6, 0, 9, Blocks.CHEST, Direction.NORTH);
        p.gearChest = new BlockPos(6, 0, 9);
        for (int x : new int[]{5, 7}) {
            p.set(x, 0, 9, Blocks.QUARTZ_PILLAR);
            p.set(x, 1, 9, Blocks.LANTERN);
        }
        p.facing(1, 0, 9, Blocks.FURNACE, Direction.NORTH);
        p.facing(2, 0, 9, Blocks.BLAST_FURNACE, Direction.NORTH);
        p.set(3, 0, 9, Blocks.CRAFTING_TABLE);
        p.facing(9, 0, 9, Blocks.ANVIL, Direction.EAST);
        for (int z = 3; z <= 5; z++) p.facing(2, 0, z, Blocks.QUARTZ_STAIRS, Direction.WEST);
        p.fill(4, 0, 3, 8, 0, 6, Blocks.BLACK_CARPET);

        p.bed(2, 5, 8, Blocks.BLACK_BED);
        p.bed(4, 5, 8, Blocks.BLACK_BED);
        p.set(3, 5, 9, Blocks.BOOKSHELF);
        p.set(3, 6, 9, Blocks.LANTERN);
        p.fill(8, 5, 9, 10, 6, 9, Blocks.BOOKSHELF);
        p.doubleChest(1, 5, 4, Direction.EAST);
        p.fill(4, 5, 3, 8, 5, 6, Blocks.WHITE_CARPET);
    }

    private void cozy(Plan p) {
        p.fill(0, -1, 0, 6, -1, 6, Blocks.COBBLESTONE);
        p.fill(1, -1, 1, 5, -1, 5, Blocks.OAK_PLANKS);
        p.set(3, -1, -1, Blocks.COBBLESTONE);
        p.walls(this.width, this.depth, 0, 0, Blocks.SPRUCE_PLANKS);
        p.walls(this.width, this.depth, 1, 2, Blocks.OAK_PLANKS);
        p.walls(this.width, this.depth, 3, 3, Blocks.SPRUCE_PLANKS);
        p.corners(this.width, this.depth, 0, 3, Blocks.SPRUCE_LOG);

        gables(p, Blocks.OAK_PLANKS);
        roof(p, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.GLASS);
        p.set(3, 5, 0, Blocks.GLASS);
        p.set(3, 5, 6, Blocks.GLASS);

        p.door(3, 0, 0, Blocks.SPRUCE_DOOR);
        p.fill(1, 1, 0, 1, 2, 0, Blocks.GLASS_PANE);
        p.fill(5, 1, 0, 5, 2, 0, Blocks.GLASS_PANE);
        p.fill(0, 1, 3, 0, 2, 3, Blocks.GLASS_PANE);
        p.fill(6, 1, 3, 6, 2, 3, Blocks.GLASS_PANE);
        p.fill(3, 1, 6, 3, 2, 6, Blocks.GLASS_PANE);

        p.bed(1, 0, 4, Blocks.RED_BED);
        p.facing(5, 0, 4, Blocks.CHEST, Direction.WEST);
        p.set(5, 0, 5, Blocks.CRAFTING_TABLE);
        p.facing(4, 0, 5, Blocks.FURNACE, Direction.NORTH);
        p.set(3, 0, 3, Blocks.RED_CARPET);
        p.facing(1, 2, 1, Blocks.WALL_TORCH, Direction.EAST);
        p.facing(5, 2, 1, Blocks.WALL_TORCH, Direction.WEST);
        p.facing(2, 2, 5, Blocks.WALL_TORCH, Direction.NORTH);
    }

    private void single(Plan p) {
        p.fill(0, -1, 0, 10, -1, 8, Blocks.STONE_BRICKS);
        p.fill(1, -1, 1, 9, -1, 7, Blocks.OAK_PLANKS);
        p.walls(this.width, this.depth, 0, 2, Blocks.STONE_BRICKS);
        p.walls(this.width, this.depth, 3, 3, Blocks.OAK_PLANKS);
        p.corners(this.width, this.depth, 0, 3, Blocks.OAK_LOG);
        p.fill(4, 0, 0, 4, 3, 0, Blocks.OAK_LOG);
        p.fill(6, 0, 0, 6, 3, 0, Blocks.OAK_LOG);

        gables(p, Blocks.OAK_PLANKS);
        roof(p, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, null);

        // Крыльцо
        p.fill(3, -1, -2, 7, -1, -1, Blocks.OAK_PLANKS);
        p.fill(3, 0, -2, 3, 2, -2, Blocks.OAK_FENCE);
        p.fill(7, 0, -2, 7, 2, -2, Blocks.OAK_FENCE);
        p.fill(3, 3, -2, 7, 3, -1, Blocks.DARK_OAK_SLAB);
        p.door(5, 0, 0, Blocks.OAK_DOOR);
        p.facing(4, 2, -1, Blocks.WALL_TORCH, Direction.NORTH);
        p.facing(6, 2, -1, Blocks.WALL_TORCH, Direction.NORTH);

        // Панорамные окна
        p.fill(1, 1, 0, 3, 2, 0, Blocks.GLASS_PANE);
        p.fill(7, 1, 0, 9, 2, 0, Blocks.GLASS_PANE);
        p.fill(2, 1, 8, 3, 2, 8, Blocks.GLASS_PANE);
        p.fill(7, 1, 8, 8, 2, 8, Blocks.GLASS_PANE);
        p.fill(0, 1, 3, 0, 2, 5, Blocks.GLASS_PANE);
        p.fill(10, 1, 3, 10, 2, 5, Blocks.GLASS_PANE);

        // Кухня
        p.facing(1, 0, 6, Blocks.CHEST, Direction.EAST);
        p.facing(1, 0, 7, Blocks.FURNACE, Direction.NORTH);
        p.facing(2, 0, 7, Blocks.SMOKER, Direction.NORTH);
        p.set(3, 0, 7, Blocks.CRAFTING_TABLE);
        // Стол и стулья
        p.set(2, 0, 3, Blocks.OAK_FENCE);
        p.set(2, 1, 3, Blocks.OAK_PRESSURE_PLATE);
        p.facing(1, 0, 3, Blocks.OAK_STAIRS, Direction.WEST);
        p.facing(3, 0, 3, Blocks.OAK_STAIRS, Direction.EAST);
        // Спальня и гостиная
        p.bed(8, 0, 6, Blocks.RED_BED);
        p.set(9, 0, 7, Blocks.BOOKSHELF);
        p.set(9, 1, 7, Blocks.LANTERN);
        p.set(7, 0, 7, Blocks.BOOKSHELF);
        p.fill(4, 0, 3, 6, 0, 5, Blocks.RED_CARPET);
        p.set(9, 0, 1, Blocks.POTTED_POPPY);

        p.facing(1, 2, 1, Blocks.WALL_TORCH, Direction.EAST);
        p.facing(9, 2, 1, Blocks.WALL_TORCH, Direction.WEST);
        p.facing(1, 2, 7, Blocks.WALL_TORCH, Direction.EAST);
        p.facing(9, 2, 7, Blocks.WALL_TORCH, Direction.WEST);
        p.facing(5, 2, 7, Blocks.WALL_TORCH, Direction.NORTH);
    }

    private void twoStorey(Plan p) {
        p.fill(0, -1, 0, 12, -1, 10, Blocks.STONE_BRICKS);
        p.fill(1, -1, 1, 11, -1, 9, Blocks.OAK_PLANKS);
        p.walls(this.width, this.depth, 0, 3, Blocks.STONE_BRICKS);
        p.walls(this.width, this.depth, 4, 4, Blocks.OAK_LOG);
        p.walls(this.width, this.depth, 5, 8, Blocks.OAK_PLANKS);
        p.corners(this.width, this.depth, 0, 8, Blocks.OAK_LOG);
        p.fill(1, 4, 1, 11, 4, 9, Blocks.SPRUCE_PLANKS);

        gables(p, Blocks.OAK_PLANKS);
        roof(p, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, null);
        p.set(6, 11, 0, Blocks.GLASS);
        p.set(6, 11, 10, Blocks.GLASS);

        // Окна обоих этажей
        for (int y : new int[]{1, 6}) {
            for (int x : new int[]{2, 9}) {
                p.fill(x, y, 0, x + 1, y + 1, 0, Blocks.GLASS_PANE);
                p.fill(x, y, 10, x + 1, y + 1, 10, Blocks.GLASS_PANE);
            }
            for (int x : new int[]{0, 12}) {
                p.fill(x, y, 3, x, y + 1, 4, Blocks.GLASS_PANE);
                p.fill(x, y, 6, x, y + 1, 7, Blocks.GLASS_PANE);
            }
        }

        // Крыльцо и балкон над ним
        p.fill(4, -1, -2, 8, -1, -1, Blocks.STONE_BRICKS);
        p.fill(4, 0, -2, 4, 3, -2, Blocks.OAK_LOG);
        p.fill(8, 0, -2, 8, 3, -2, Blocks.OAK_LOG);
        p.fill(4, 4, -2, 8, 4, -1, Blocks.SPRUCE_PLANKS);
        p.fill(4, 5, -2, 8, 5, -2, Blocks.OAK_FENCE);
        p.set(4, 5, -1, Blocks.OAK_FENCE);
        p.set(8, 5, -1, Blocks.OAK_FENCE);
        p.door(6, 0, 0, Blocks.OAK_DOOR);
        p.door(6, 5, 0, Blocks.OAK_DOOR);
        for (int x : new int[]{5, 7}) {
            p.facing(x, 2, -1, Blocks.WALL_TORCH, Direction.NORTH);
            p.facing(x, 6, -1, Blocks.WALL_TORCH, Direction.NORTH);
        }

        // Лестница вдоль правой стены, проём и перила
        p.fill(11, 4, 3, 11, 4, 6, Blocks.AIR);
        for (int i = 0; i < 5; i++) {
            p.facing(11, i, 3 + i, Blocks.OAK_STAIRS, Direction.SOUTH);
        }
        p.fill(10, 5, 3, 10, 5, 6, Blocks.OAK_FENCE);
        p.set(11, 5, 2, Blocks.OAK_FENCE);

        // Первый этаж: кухня, столовая, гостиная
        p.facing(1, 0, 8, Blocks.CHEST, Direction.EAST);
        p.facing(1, 0, 9, Blocks.FURNACE, Direction.NORTH);
        p.facing(2, 0, 9, Blocks.SMOKER, Direction.NORTH);
        p.set(3, 0, 9, Blocks.CRAFTING_TABLE);
        p.set(4, 0, 9, Blocks.BARREL);
        for (int z = 4; z <= 5; z++) {
            p.set(3, 0, z, Blocks.OAK_FENCE);
            p.set(3, 1, z, Blocks.OAK_PRESSURE_PLATE);
            p.facing(2, 0, z, Blocks.OAK_STAIRS, Direction.WEST);
            p.facing(4, 0, z, Blocks.OAK_STAIRS, Direction.EAST);
        }
        for (int x = 7; x <= 9; x++) {
            p.facing(x, 0, 8, Blocks.SPRUCE_STAIRS, Direction.SOUTH);
        }
        p.fill(7, 0, 9, 9, 1, 9, Blocks.BOOKSHELF);
        p.fill(6, 0, 4, 9, 0, 7, Blocks.RED_CARPET);
        for (int x : new int[]{3, 8}) {
            for (int z : new int[]{3, 7}) {
                p.facing(x, 3, z, Blocks.LANTERN, null);
            }
        }
        p.facing(1, 2, 1, Blocks.WALL_TORCH, Direction.EAST);
        p.facing(11, 2, 1, Blocks.WALL_TORCH, Direction.WEST);

        // Второй этаж: спальня, кабинет, библиотека
        p.bed(2, 5, 8, Blocks.RED_BED);
        p.bed(4, 5, 8, Blocks.WHITE_BED);
        p.set(3, 5, 9, Blocks.BOOKSHELF);
        p.set(3, 6, 9, Blocks.LANTERN);
        p.facing(1, 5, 7, Blocks.CHEST, Direction.EAST);
        p.set(1, 5, 2, Blocks.CRAFTING_TABLE);
        p.facing(2, 5, 2, Blocks.OAK_STAIRS, Direction.EAST);
        p.fill(7, 5, 9, 9, 6, 9, Blocks.BOOKSHELF);
        p.fill(5, 5, 3, 8, 5, 6, Blocks.LIGHT_BLUE_CARPET);
        for (int z : new int[]{1, 9}) {
            p.facing(1, 7, z, Blocks.WALL_TORCH, Direction.EAST);
            p.facing(11, 7, z, Blocks.WALL_TORCH, Direction.WEST);
        }
        p.facing(6, 7, 9, Blocks.WALL_TORCH, Direction.NORTH);
    }

    /** Треугольные фронтоны над передней и задней стенами. */
    private void gables(Plan p, Block block) {
        for (int x = 0; x < width; x++) {
            int roofY = wallHeight - 1 + Math.min(x + 1, width - x);
            for (int y = wallHeight; y < roofY; y++) {
                p.set(x, y, 0, block);
                p.set(x, y, depth - 1, block);
            }
        }
    }

    /** Двускатная крыша со свесами. middle != null заменяет скаты между торцами. */
    private void roof(Plan p, Block stairs, Block ridge, Block middle) {
        int half = width / 2;
        for (int z = -1; z <= depth; z++) {
            boolean edge = z == -1 || z == depth;
            for (int i = 0; i <= half; i++) {
                int y = wallHeight - 1 + i;
                if (middle != null && !edge) {
                    p.set(i - 1, y, z, middle);
                    p.set(width - i, y, z, middle);
                } else {
                    p.facing(i - 1, y, z, stairs, Direction.EAST);
                    p.facing(width - i, y, z, stairs, Direction.WEST);
                }
            }
            p.set(half, wallHeight + half, z, ridge);
        }
    }

    private static final class Plan {
        final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        final Map<BlockPos, String> signs = new LinkedHashMap<>();
        BlockPos gearChest;

        void sign(int x, int y, int z, Direction direction, String text) {
            facing(x, y, z, Blocks.OAK_WALL_SIGN, direction);
            signs.put(new BlockPos(x, y, z), text);
        }

        void barrel(int x, int y, int z) {
            state(x, y, z, Blocks.BARREL.getDefaultState().with(Properties.FACING, Direction.UP));
        }

        void button(int x, int y, int z, Direction direction) {
            state(x, y, z, Blocks.STONE_BUTTON.getDefaultState()
                    .with(Properties.BLOCK_FACE, BlockFace.WALL)
                    .with(Properties.HORIZONTAL_FACING, direction));
        }

        /** Большой сундук вдоль оси z (на z и z+1), фасадом на восток или запад. */
        void doubleChest(int x, int y, int z, Direction direction) {
            BlockState state = Blocks.CHEST.getDefaultState().with(Properties.HORIZONTAL_FACING, direction);
            boolean east = direction == Direction.EAST;
            state(x, y, z, state.with(Properties.CHEST_TYPE, east ? ChestType.LEFT : ChestType.RIGHT));
            state(x, y, z + 1, state.with(Properties.CHEST_TYPE, east ? ChestType.RIGHT : ChestType.LEFT));
        }

        void state(int x, int y, int z, BlockState state) {
            blocks.put(new BlockPos(x, y, z), state);
        }

        void set(int x, int y, int z, Block block) {
            state(x, y, z, block.getDefaultState());
        }

        /** Для фонаря (direction == null) ставит подвесной вариант. */
        void facing(int x, int y, int z, Block block, Direction direction) {
            BlockState state = block.getDefaultState();
            state(x, y, z, direction == null
                    ? state.with(Properties.HANGING, true)
                    : state.with(Properties.HORIZONTAL_FACING, direction));
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
            for (int x = x1; x <= x2; x++)
                for (int y = y1; y <= y2; y++)
                    for (int z = z1; z <= z2; z++)
                        set(x, y, z, block);
        }

        void walls(int w, int d, int y1, int y2, Block block) {
            fill(0, y1, 0, w - 1, y2, 0, block);
            fill(0, y1, d - 1, w - 1, y2, d - 1, block);
            fill(0, y1, 0, 0, y2, d - 1, block);
            fill(w - 1, y1, 0, w - 1, y2, d - 1, block);
        }

        void corners(int w, int d, int y1, int y2, Block block) {
            for (int x : new int[]{0, w - 1})
                for (int z : new int[]{0, d - 1})
                    fill(x, y1, z, x, y2, z, block);
        }

        void door(int x, int y, int z, Block door) {
            BlockState state = door.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.SOUTH);
            state(x, y, z, state.with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
            state(x, y + 1, z, state.with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        }

        void bed(int x, int y, int z, Block bed) {
            BlockState state = bed.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.SOUTH);
            state(x, y, z, state.with(Properties.BED_PART, BedPart.FOOT));
            state(x, y, z + 1, state.with(Properties.BED_PART, BedPart.HEAD));
        }
    }
}
