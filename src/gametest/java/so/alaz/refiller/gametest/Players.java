package so.alaz.refiller.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Mock players stand at (1, 1, 1) of the test structure and are removed before a test ends. */
final class Players {
    private Players() {
    }

    static ServerPlayer survival(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }

    static void remove(GameTestHelper helper, ServerPlayer player) {
        player.closeContainer();
        helper.getLevel().getServer().getPlayerList().remove(player);
    }
}
