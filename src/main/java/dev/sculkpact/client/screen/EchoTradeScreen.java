package dev.sculkpact.client.screen;

import dev.sculkpact.menu.EchoTradeMenu;
import dev.sculkpact.menu.EchoTradeResult;
import dev.sculkpact.net.SculkPactNetworking;
import dev.sculkpact.net.SculkPactNetworking.TradeSummary;
import dev.sculkpact.net.SculkPactNetworking.TradeRequestPayload;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 回响交易 GUI（客户端渲染 + 点击翻译为网络请求）。
 *
 * <p>只做渲染与交互：显示同步来的 echo/alert 与交易条目列表，点击条目即向服务端发送
 * {@link TradeRequestPayload}。不做客户端预测扣值，扣减与放行完全由服务端权威判定，
 * 服务端拒绝时仅显示提示且不产物品。</p>
 *
 * <p>本类引用 {@code net.minecraft.client.*}，仅由客户端入口注册，服务端不加载。</p>
 */
public class EchoTradeScreen extends AbstractContainerScreen<EchoTradeMenu> {
    private static final int ROW_HEIGHT = 18;
    private static final int LIST_TOP = 38;
    private static final int LIST_LEFT = 8;
    private static final int LIST_WIDTH = 160;

    public EchoTradeScreen(EchoTradeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        this.imageWidth = 176;
        this.imageHeight = 200;
        this.leftPos = (this.width - this.imageWidth) / 2;
        this.topPos = (this.height - this.imageHeight) / 2;
        super.init();
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float v, int i, int j) {
        guiGraphics.fill(this.leftPos, this.topPos,
                this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xFF141420);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.leftPos + 8, this.topPos + 6, 0xFFFFFFFF);

        ContainerData data = this.menu.getData();
        int echo = data.get(EchoTradeMenu.DATA_ECHO);
        guiGraphics.drawString(this.font,
                Component.translatable("screen.sculkpact.echo_trade.echo", echo),
                this.leftPos + 8, this.topPos + 20, 0xFF46D5C5);
        guiGraphics.drawString(this.font,
                Component.translatable("screen.sculkpact.echo_trade.alert",
                        data.get(EchoTradeMenu.DATA_ALERT)),
                this.leftPos + 8, this.topPos + 34, 0xFFE0A046);

        List<TradeSummary> entries = SculkPactNetworking.getClientTradeList();
        int y = this.topPos + LIST_TOP;
        for (TradeSummary entry : entries) {
            boolean unlocked = isUnlocked(entry, echo);
            int color = unlocked ? 0xFFFFFFFF : 0xFF888888;
            guiGraphics.drawString(this.font,
                    Component.translatable("sculkpact.trade." + entry.id().getPath()),
                    this.leftPos + LIST_LEFT, y, color);
            guiGraphics.drawString(this.font,
                    Component.translatable("screen.sculkpact.echo_trade.cost", entry.cost()),
                    this.leftPos + LIST_LEFT + 100, y, color);
            Item item = BuiltInRegistries.ITEM.get(entry.resultItem());
            if (item != Items.AIR) {
                guiGraphics.renderItem(new ItemStack(item, 1),
                        this.leftPos + LIST_LEFT + LIST_WIDTH - 16, y - 2);
            }
            y += ROW_HEIGHT;
        }

        EchoTradeResult result = SculkPactNetworking.pollClientResult();
        if (result != null) {
            guiGraphics.drawString(this.font,
                    Component.translatable(result.messageKey()),
                    this.leftPos + 8, this.topPos + this.imageHeight - 12,
                    result.success() ? 0xFF66FF66 : 0xFFFF6666);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                List<TradeSummary> entries = SculkPactNetworking.getClientTradeList();
                if (row < entries.size()) {
                    TradeSummary entry = entries.get(row);
                    ContainerData data = this.menu.getData();
                    if (isUnlocked(entry, data.get(EchoTradeMenu.DATA_ECHO))) {
                        int traderId = data.get(EchoTradeMenu.DATA_TRADER_ID);
                        ClientPlayNetworking.send(new TradeRequestPayload(traderId, entry.id()));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean isUnlocked(TradeSummary entry, int echo) {
        return entry.unlockValue() <= 0 || echo >= entry.unlockValue();
    }

    private int rowAt(double mouseX, double mouseY) {
        int x = (int) (mouseX - this.leftPos);
        int y = (int) (mouseY - this.topPos);
        if (x < LIST_LEFT || x > LIST_LEFT + LIST_WIDTH) {
            return -1;
        }
        if (y < LIST_TOP) {
            return -1;
        }
        return (y - LIST_TOP) / ROW_HEIGHT;
    }
}
