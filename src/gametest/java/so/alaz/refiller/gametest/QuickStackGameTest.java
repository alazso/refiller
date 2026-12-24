package so.alaz.refiller.gametest;

import eu.pb4.common.protection.api.CommonProtection;
import eu.pb4.common.protection.api.ProtectionProvider;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.resources.Identifier;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import so.alaz.refiller.config.DepositPolicy;
import so.alaz.refiller.config.ServerPolicy;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.RefillerPayloads.QuickStackRequest;
import so.alaz.refiller.network.ResultStatus;
import so.alaz.refiller.server.QuickStackService;

public class QuickStackGameTest {
    private static final BlockPos CHEST = new BlockPos(3, 1, 1);

    private static OperationResult quickStack(ServerPlayer player, int range, boolean includeHotbar, DepositPolicy policy) {
        return QuickStackService.run(player, new QuickStackRequest(range, 3, includeHotbar, policy.ordinal()), ServerPolicy.defaults());
    }

    private static OperationResult quickStack(ServerPlayer player) {
        return quickStack(player, 6, false, DepositPolicy.MATCHING_ONLY);
    }

    private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos, ItemStack... contents) {
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
        for (int i = 0; i < contents.length; i++) {
            chest.setItem(i, contents[i]);
        }
        return chest;
    }

    private static int count(Container container, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).is(item)) {
                total += container.getItem(i).getCount();
            }
        }
        return total;
    }

    private static int mainCount(ServerPlayer player, net.minecraft.world.item.Item item) {
        int total = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (inventory.getItem(i).is(item)) {
                total += inventory.getItem(i).getCount();
            }
        }
        return total;
    }

    @GameTest
    public void depositsMatchingItemsIntoANearbyChest(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = chest(helper, CHEST, new ItemStack(Items.COBBLESTONE, 10));
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 64));
            player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 6));
            player.getInventory().setItem(11, new ItemStack(Items.DIRT, 5));

            OperationResult result = quickStack(player);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.SUCCESS, "status");
            helper.assertValueEqual(result.itemsMoved(), 70, "items moved");
            helper.assertValueEqual(result.containers(), 1, "containers");
            helper.assertValueEqual(count(chest, Items.COBBLESTONE), 80, "cobblestone in the chest");
            helper.assertValueEqual(mainCount(player, Items.COBBLESTONE), 0, "cobblestone left on the player");
            helper.assertValueEqual(mainCount(player, Items.DIRT), 5, "dirt left on the player");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void leavesALockedChestUnchanged(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = chest(helper, CHEST);
            ItemStack lockedChest = new ItemStack(Items.CHEST);
            lockedChest.set(DataComponents.LOCK, new LockCode(ItemPredicate.Builder.item().of(BuiltInRegistries.ITEM, Items.STICK).build()));
            chest.applyComponentsFromItemStack(lockedChest);
            chest.setItem(0, new ItemStack(Items.COBBLESTONE, 10));
            helper.assertTrue(chest.isLocked(), "the chest is locked");
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 20));

            OperationResult result = quickStack(player);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.NOTHING_TO_DO, "status");
            helper.assertValueEqual(count(chest, Items.COBBLESTONE), 10, "cobblestone in the chest");
            helper.assertValueEqual(mainCount(player, Items.COBBLESTONE), 20, "cobblestone on the player");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    private static ChestBlockEntity[] doubleChest(GameTestHelper helper) {
        BlockState left = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH)
            .setValue(ChestBlock.TYPE, ChestType.LEFT);
        BlockPos leftPos = helper.absolutePos(CHEST);
        BlockPos rightPos = ChestBlock.getConnectedBlockPos(leftPos, left);
        helper.getLevel().setBlockAndUpdate(leftPos, left);
        helper.getLevel().setBlockAndUpdate(rightPos, left.setValue(ChestBlock.TYPE, ChestType.RIGHT));
        return new ChestBlockEntity[]{
            (ChestBlockEntity) helper.getLevel().getBlockEntity(leftPos),
            (ChestBlockEntity) helper.getLevel().getBlockEntity(rightPos)};
    }

    @GameTest
    public void treatsADoubleChestAsOneContainer(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity[] halves = doubleChest(helper);
            halves[0].setItem(0, new ItemStack(Items.COBBLESTONE, 1));
            for (int i = 1; i < 27; i++) {
                halves[0].setItem(i, new ItemStack(Items.DIRT, 64));
            }
            halves[1].setItem(0, new ItemStack(Items.COBBLESTONE, 1));
            for (int i = 1; i < 27; i++) {
                halves[1].setItem(i, new ItemStack(Items.DIRT, 64));
            }
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 64));
            player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 36));

            OperationResult result = quickStack(player);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.SUCCESS, "status");
            helper.assertValueEqual(result.containers(), 1, "containers");
            helper.assertValueEqual(result.itemsMoved(), 100, "items moved");
            int a = count(halves[0], Items.COBBLESTONE);
            int b = count(halves[1], Items.COBBLESTONE);
            helper.assertValueEqual(Math.max(a, b), 64, "cobblestone in the half filled first");
            helper.assertValueEqual(Math.min(a, b), 38, "cobblestone in the other half");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void aDoubleChestWithOneLockedHalfIsLeftUnchanged(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity[] halves = doubleChest(helper);
            ItemStack lockedChest = new ItemStack(Items.CHEST);
            lockedChest.set(DataComponents.LOCK, new LockCode(ItemPredicate.Builder.item().of(BuiltInRegistries.ITEM, Items.STICK).build()));
            halves[1].applyComponentsFromItemStack(lockedChest);
            halves[0].setItem(0, new ItemStack(Items.COBBLESTONE, 1));
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 20));

            OperationResult result = quickStack(player);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.NOTHING_TO_DO, "status");
            helper.assertValueEqual(count(halves[0], Items.COBBLESTONE), 1, "cobblestone in the unlocked half");
            helper.assertValueEqual(mainCount(player, Items.COBBLESTONE), 20, "cobblestone on the player");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void leavesAChestOutOfRangeUnchanged(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = chest(helper, new BlockPos(5, 1, 1), new ItemStack(Items.COBBLESTONE, 1));
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 20));

            OperationResult result = quickStack(player, 2, false, DepositPolicy.MATCHING_ONLY);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.NOTHING_TO_DO, "status");
            helper.assertValueEqual(count(chest, Items.COBBLESTONE), 1, "cobblestone in the chest");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void neverMovesArmorOrTheOffhand(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = chest(helper, CHEST, new ItemStack(Items.IRON_HELMET), new ItemStack(Items.SHIELD),
                new ItemStack(Items.TORCH, 1));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TORCH, 32));
            player.getInventory().setItem(9, new ItemStack(Items.IRON_HELMET));

            quickStack(player, 6, true, DepositPolicy.MATCHING_ONLY);

            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "the worn helmet stayed");
            helper.assertValueEqual(player.getItemBySlot(EquipmentSlot.OFFHAND).getCount(), 32, "torches in the offhand");
            helper.assertValueEqual(count(chest, Items.IRON_HELMET), 2, "helmets in the chest");
            helper.assertValueEqual(count(chest, Items.TORCH), 1, "torches in the chest");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void keepsTheHotbarUnlessItIsIncluded(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = chest(helper, CHEST, new ItemStack(Items.COBBLESTONE, 1));
            player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 5));

            quickStack(player, 6, false, DepositPolicy.MATCHING_ONLY);
            helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 5, "hotbar cobblestone kept");

            quickStack(player, 6, true, DepositPolicy.MATCHING_ONLY);
            helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "hotbar cobblestone moved");
            helper.assertValueEqual(count(chest, Items.COBBLESTONE), 6, "cobblestone in the chest");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void anEmptyContainerTakesOneKindOfItem(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            helper.setBlock(CHEST, Blocks.BARREL);
            BarrelBlockEntity barrel = helper.getBlockEntity(CHEST, BarrelBlockEntity.class);
            player.getInventory().setItem(9, new ItemStack(Items.DIRT, 10));
            player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 10));

            OperationResult matchingOnly = quickStack(player, 6, false, DepositPolicy.MATCHING_ONLY);
            helper.assertValueEqual(matchingOnly.resultStatus(), ResultStatus.NOTHING_TO_DO, "matching only ignores the empty barrel");

            OperationResult result = quickStack(player, 6, false, DepositPolicy.MATCHING_OR_EMPTY_CONTAINER);
            helper.assertValueEqual(result.resultStatus(), ResultStatus.SUCCESS, "status");
            helper.assertValueEqual(count(barrel, Items.DIRT), 10, "dirt in the barrel");
            helper.assertValueEqual(count(barrel, Items.COBBLESTONE), 0, "cobblestone in the barrel");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void keepsShulkerBoxesOutOfShulkerBoxes(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            helper.setBlock(CHEST, Blocks.SHULKER_BOX);
            ShulkerBoxBlockEntity box = helper.getBlockEntity(CHEST, ShulkerBoxBlockEntity.class);
            player.getInventory().setItem(9, new ItemStack(Items.SHULKER_BOX));
            player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 10));

            quickStack(player, 6, false, DepositPolicy.MATCHING_OR_EMPTY_CONTAINER);

            helper.assertTrue(player.getInventory().getItem(9).is(Items.SHULKER_BOX), "the shulker box item stayed");
            helper.assertValueEqual(count(box, Items.SHULKER_BOX), 0, "shulker boxes inside the box");
            helper.assertValueEqual(count(box, Items.COBBLESTONE), 10, "cobblestone inside the box");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void skipsAChestThatHasNotRolledItsLoot(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = chest(helper, CHEST);
            chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1L);
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 10));

            quickStack(player, 6, false, DepositPolicy.MATCHING_OR_EMPTY_CONTAINER);

            helper.assertTrue(chest.getLootTable() != null, "the loot table is still pending");
            helper.assertValueEqual(mainCount(player, Items.COBBLESTONE), 10, "cobblestone on the player");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void skipsABlockedChest(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = chest(helper, CHEST, new ItemStack(Items.COBBLESTONE, 1));
            helper.setBlock(CHEST.above(), Blocks.STONE);
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 10));

            quickStack(player);

            helper.assertValueEqual(count(chest, Items.COBBLESTONE), 1, "cobblestone in the chest");
            helper.assertValueEqual(mainCount(player, Items.COBBLESTONE), 10, "cobblestone on the player");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void aClaimThatDeniesInteractionKeepsTheChestUnchanged(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        BlockPos claimed = helper.absolutePos(CHEST);
        Identifier id = Identifier.fromNamespaceAndPath("refiller-gametest", "claim_" + claimed.asLong());
        CommonProtection.register(id, new ProtectionProvider() {
            @Override
            public boolean isProtected(Level level, BlockPos pos) {
                return pos.equals(claimed);
            }

            @Override
            public boolean isAreaProtected(Level level, AABB area) {
                return area.intersects(new AABB(claimed));
            }

            @Override
            public boolean canInteractBlock(Level level, BlockPos pos, NameAndId profile, Player who) {
                return !pos.equals(claimed);
            }
        });
        try {
            ChestBlockEntity chest = chest(helper, CHEST, new ItemStack(Items.COBBLESTONE, 1));
            ChestBlockEntity open = chest(helper, new BlockPos(1, 1, 3), new ItemStack(Items.COBBLESTONE, 1));
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 10));

            OperationResult result = quickStack(player);

            helper.assertValueEqual(result.containers(), 1, "containers");
            helper.assertValueEqual(count(chest, Items.COBBLESTONE), 1, "cobblestone in the claimed chest");
            helper.assertValueEqual(count(open, Items.COBBLESTONE), 11, "cobblestone in the unclaimed chest");
        } finally {
            CommonProtection.remove(id);
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void aDisabledServerChangesNothing(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = chest(helper, CHEST, new ItemStack(Items.COBBLESTONE, 1));
            player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 10));
            ServerPolicy d = ServerPolicy.defaults();
            ServerPolicy off = new ServerPolicy(false, d.maxHorizontalRange(), d.maxVerticalRange(),
                d.maxContainersPerOperation(), d.requestCooldownTicks(), d.maxOperationsPerTick(), d.allowEmptyContainerDeposit(), d.metrics());

            OperationResult result = QuickStackService.run(player, new QuickStackRequest(6, 3, false, 0), off);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.DISABLED, "status");
            helper.assertValueEqual(count(chest, Items.COBBLESTONE), 1, "cobblestone in the chest");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }
}
