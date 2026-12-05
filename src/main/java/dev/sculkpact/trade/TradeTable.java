package dev.sculkpact.trade;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/**
 * 兑换表容器（数据驱动）。首次使用前为空表，资源重载后由 {@link TradeTableLoader} 装入。
 * 支持同名 id 覆盖（后读取的文件覆盖先读取的）。
 */
public final class TradeTable {
    private static volatile TradeTable instance = new TradeTable(List.of());

    private final List<TradeEntry> entries;
    private final Map<ResourceLocation, TradeEntry> byId;

    public TradeTable(List<TradeEntry> entries) {
        this.entries = List.copyOf(entries);
        Map<ResourceLocation, TradeEntry> map = new LinkedHashMap<>();
        for (TradeEntry entry : entries) {
            map.put(entry.id(), entry);
        }
        this.byId = Map.copyOf(map);
    }

    /** 当前兑换表（永不为 null）。 */
    public static TradeTable get() {
        return instance;
    }

    static void install(TradeTable table) {
        instance = table;
    }

    /** 全部条目（只读）。C2 打开 GUI 时按此生成条目列表。 */
    public List<TradeEntry> getEntries() {
        return entries;
    }

    public Optional<TradeEntry> getById(ResourceLocation id) {
        return Optional.ofNullable(byId.get(id));
    }

    /** 当前总回声值下已解锁的条目。 */
    public List<TradeEntry> getUnlockedEntries(int echoTotal) {
        List<TradeEntry> out = new ArrayList<>();
        for (TradeEntry entry : entries) {
            if (entry.isUnlocked(echoTotal)) {
                out.add(entry);
            }
        }
        return out;
    }

    /** 供 C2 校验：条目是否解锁且回声值足够。 */
    public boolean canTrade(TradeEntry entry, int echoTotal) {
        return entry.isUnlocked(echoTotal) && echoTotal >= entry.cost();
    }
}