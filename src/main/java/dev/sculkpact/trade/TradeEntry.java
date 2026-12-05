package dev.sculkpact.trade;

import dev.sculkpact.SculkPact;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 单条兑换定义（数据驱动）。
 *
 * <p>对应 {@code data/sculkpact/trades/*.json} 数组元素：
 * {@code id} / {@code cost} / {@code result{item,count}} / {@code weight} / {@code unlock}（可选）。</p>
 */
public final class TradeEntry {
    private final ResourceLocation id;
    private final int cost;
    private final ItemStack result;
    private final int weight;
    private final Unlock unlock;

    public TradeEntry(ResourceLocation id, int cost, ItemStack result, int weight, Unlock unlock) {
        this.id = id;
        this.cost = cost;
        this.result = result;
        this.weight = weight;
        this.unlock = unlock;
    }

    /** 解锁条件（可选）。缺省 = 始终可用。 */
    public record Unlock(String type, int value) {
        public boolean test(int echoTotal) {
            String t = type == null ? "" : type;
            return switch (t) {
                case "echo_total", "echo" -> echoTotal >= value;
                case "always", "" -> true;
                default -> {
                    SculkPact.LOGGER.warn("Unknown unlock type {}, treating as unlocked", t);
                    yield true;
                }
            };
        }
    }

    public ResourceLocation id() {
        return id;
    }

    public int cost() {
        return cost;
    }

    public int weight() {
        return weight;
    }

    public Unlock unlock() {
        return unlock;
    }

    /** 产物模板（调用方须 copy() 后再发放，避免条目间共享可变堆叠）。 */
    public ItemStack result() {
        return result;
    }

    public ItemStack createResult() {
        return result.copy();
    }

    /** 当前总回声值下是否已解锁。 */
    public boolean isUnlocked(int echoTotal) {
        return unlock == null || unlock.test(echoTotal);
    }

    /** 事件 id 归一化（去空白、转小写）。 */
    public static String normalizeEventId(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    /** 解析 {@code namespace:path} 形式的 id；无命名空间时默认 minecraft。 */
    public static ResourceLocation parseId(String raw) {
        String s = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        int i = s.indexOf(':');
        if (i < 0) {
            return ResourceLocation.fromNamespaceAndPath("minecraft", s);
        }
        return ResourceLocation.fromNamespaceAndPath(s.substring(0, i), s.substring(i + 1));
    }
}