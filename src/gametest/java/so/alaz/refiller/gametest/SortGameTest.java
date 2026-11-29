package so.alaz.refiller.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import so.alaz.refiller.config.ServerPolicy;
import so.alaz.refiller.config.SortMode;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.RefillerPayloads.SortRequest;
import so.alaz.refiller.network.ResultStatus;
import so.alaz.refiller.network.SortTarget;
import so.alaz.refiller.server.SortService;

public class SortGameTest {
    private static final BlockPos CHEST = new BlockPos(2, 1, 1);

    private static OperationResult sort(ServerPlayer player, int containerId, SortTarget target, SortMode mode) {
        return SortService.run(player, new SortRequest(containerId, target.ordinal(), mode.ordinal()), ServerPolicy.defaults());
    }

    private static ChestBlockEntity openChest(GameTestHelper helper, ServerPlayer player) {
        helper.setBlock(CHEST, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
        chest.setItem(0, new ItemStack(Items.STONE, 30));
        chest.setItem(4, new ItemStack(Items.APPLE, 3));
        chest.setItem(9, new ItemStack(Items.STONE, 50));
        chest.setItem(20, new ItemStack(Items.DIAMOND_SWORD));
        player.openMenu(chest);
        helper.assertTrue(player.containerMenu instanceof ChestMenu, "a chest menu is open");
        return chest;
    }

    @GameTest
    public void sortsTheOpenChest(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = openChest(helper, player);

            OperationResult result = sort(player, player.containerMenu.containerId, SortTarget.CONTAINER, SortMode.NAME);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.SUCCESS, "status");
            helper.assertTrue(chest.getItem(0).is(Items.APPLE), "apple first");
            helper.assertTrue(chest.getItem(1).is(Items.DIAMOND_SWORD), "sword second");
            helper.assertValueEqual(chest.getItem(2).getCount(), 64, "full stone stack");
            helper.assertValueEqual(chest.getItem(3).getCount(), 16, "stone remainder");
            helper.assertTrue(chest.getItem(4).isEmpty(), "the rest is empty");

            OperationResult again = sort(player, player.containerMenu.containerId, SortTarget.CONTAINER, SortMode.NAME);
            helper.assertValueEqual(again.resultStatus(), ResultStatus.NOTHING_TO_DO, "sorting sorted slots");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void refusesAMenuThatIsNoLongerOpen(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = openChest(helper, player);

            OperationResult result = sort(player, player.containerMenu.containerId + 1, SortTarget.CONTAINER, SortMode.NAME);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.STALE, "status");
            helper.assertValueEqual(chest.getItem(0).getCount(), 30, "the chest is unchanged");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void refusesWhileTheCursorHoldsAnItem(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            ChestBlockEntity chest = openChest(helper, player);
            player.containerMenu.setCarried(new ItemStack(Items.DIRT, 4));

            OperationResult result = sort(player, player.containerMenu.containerId, SortTarget.CONTAINER, SortMode.NAME);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.DENIED, "status");
            helper.assertValueEqual(chest.getItem(0).getCount(), 30, "the chest is unchanged");
            player.containerMenu.setCarried(ItemStack.EMPTY);
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void refusesAFurnace(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            helper.setBlock(CHEST, Blocks.FURNACE);
            FurnaceBlockEntity furnace = helper.getBlockEntity(CHEST, FurnaceBlockEntity.class);
            furnace.setItem(0, new ItemStack(Items.RAW_IRON, 3));
            furnace.setItem(1, new ItemStack(Items.COAL, 2));
            player.openMenu(furnace);

            OperationResult result = sort(player, player.containerMenu.containerId, SortTarget.CONTAINER, SortMode.NAME);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.UNSUPPORTED, "status");
            helper.assertTrue(furnace.getItem(0).is(Items.RAW_IRON), "the input slot is unchanged");
            helper.assertTrue(furnace.getItem(1).is(Items.COAL), "the fuel slot is unchanged");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest
    public void playerSortLeavesTheHotbarArmorAndOffhand(GameTestHelper helper) {
        ServerPlayer player = Players.survival(helper);
        try {
            player.getInventory().setItem(0, new ItemStack(Items.STONE, 3));
            player.getInventory().setItem(20, new ItemStack(Items.STONE, 5));
            player.getInventory().setItem(30, new ItemStack(Items.APPLE, 2));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.STONE, 7));

            OperationResult result = sort(player, player.containerMenu.containerId, SortTarget.PLAYER, SortMode.NAME);

            helper.assertValueEqual(result.resultStatus(), ResultStatus.SUCCESS, "status");
            helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 3, "hotbar stone kept in place");
            helper.assertTrue(player.getInventory().getItem(9).is(Items.APPLE), "apple first in the main inventory");
            helper.assertValueEqual(player.getInventory().getItem(10).getCount(), 5, "stone second");
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "helmet kept");
            helper.assertValueEqual(player.getItemBySlot(EquipmentSlot.OFFHAND).getCount(), 7, "offhand kept");
        } finally {
            Players.remove(helper, player);
        }
        helper.succeed();
    }
}
