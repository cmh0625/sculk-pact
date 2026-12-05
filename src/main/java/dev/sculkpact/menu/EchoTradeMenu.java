package dev.sculkpact.menu;

import dev.sculkpact.entity.EchoTrader;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * 回响交易菜单（ScreenHandler，服务端权威）。
 *
 * <p>服务端实例持有该 {@link EchoTrader} 引用，并通过 {@link ContainerData}（3 个 int 槽：
 * 回声值 / 警觉值 / trader 实体 id）把双计量与交易者标识同步到客户端。客户端实例由
 * {@code MenuType} 的 {@code MenuSupplier} 构造，此时 trader 为 {@code null}，仅用于渲染
 * 与发起交易请求。</p>
 *
 * <p>交易结算不在菜单内完成：客户端把「点击某条目」翻译成网络请求，服务端在网络处理器中
 * 校验解锁 + {@code tryConsumeEcho(cost)}，成功才发放产物（见 {@code SculkPactNetworking}）。</p>
 */
public class EchoTradeMenu extends AbstractContainerMenu {
    /** ContainerData 槽位：回声值。 */
    public static final int DATA_ECHO = 0;
    /** ContainerData 槽位：警觉值（整数化）。 */
    public static final int DATA_ALERT = 1;
    /** ContainerData 槽位：trader 实体 id（客户端发起请求所需）。 */
    public static final int DATA_TRADER_ID = 2;

    private final EchoTrader trader;
    private final ContainerData data;

    /** 客户端/同步包构造：无 trader 引用。 */
    public EchoTradeMenu(MenuType<?> type, int containerId, Inventory inventory) {
        this(type, containerId, inventory, null);
    }

    /** 服务端构造：持有 trader 引用。 */
    public EchoTradeMenu(MenuType<?> type, int containerId, Inventory inventory, EchoTrader trader) {
        super(type, containerId);
        this.trader = trader;
        this.data = new SimpleContainerData(3);
        this.addDataSlots(data);
    }

    /** 当前菜单绑定的 trader（客户端为 null）。 */
    public EchoTrader getTrader() {
        return trader;
    }

    /** 同步数据（echo / alert / traderId）。 */
    public ContainerData getData() {
        return data;
    }

    @Override
    public boolean stillValid(Player player) {
        // 客户端菜单无 trader，始终有效；服务端校验 trader 仍在本世界且未移除。
        return trader == null || (!trader.isRemoved() && trader.level() == player.level());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // 本菜单无物品槽，不提供快速移动。
        return ItemStack.EMPTY;
    }

    @Override
    public void broadcastChanges() {
        if (trader != null && !trader.isRemoved()) {
            data.set(DATA_ECHO, trader.getEcho());
            data.set(DATA_ALERT, Math.round(trader.getAlert()));
            data.set(DATA_TRADER_ID, trader.getId());
        }
        super.broadcastChanges();
    }
}
