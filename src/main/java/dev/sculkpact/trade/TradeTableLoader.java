package dev.sculkpact.trade;

import dev.sculkpact.SculkPact;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 兑换表加载器（数据驱动）。
 *
 * <p>数据来源：{@code data/sculkpact/trades/*.json}。支持数据包追加（不同文件名）与
 * 同名 id 覆盖（同 id 后者覆盖前者）。空表或解析失败不影响启动。</p>
 */
public final class TradeTableLoader extends SimpleJsonResourceReloadListener
        implements IdentifiableResourceReloadListener {
    private static final Gson GSON = new Gson();
    private static final String DIRECTORY = "trades";

    public TradeTableLoader() {
        super(GSON, DIRECTORY);
    }

    /** 注册资源重载监听（服务端数据包）。在 onInitialize 调用。 */
    public static void init() {
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new TradeTableLoader());
        SculkPact.LOGGER.info("TradeTable reload listener registered");
    }

    /** 立即（同步）重扫兑换表，供 /sculkpact reload 使用。 */
    public static void reloadNow(ResourceManager manager) {
        Map<ResourceLocation, JsonElement> map = new HashMap<>();
        SimpleJsonResourceReloadListener.scanDirectory(manager, DIRECTORY, GSON, map);
        new TradeTableLoader().apply(map, manager, InactiveProfiler.INSTANCE);
    }

    @Override
    public ResourceLocation getFabricId() {
        return ResourceLocation.fromNamespaceAndPath(SculkPact.MOD_ID, "trade_table");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> object, ResourceManager manager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, TradeEntry> merged = new LinkedHashMap<>();
        object.keySet().stream()
                .sorted(Comparator.comparing(ResourceLocation::toString))
                .forEach(key -> parseFile(object.get(key), merged));
        TradeTable.install(new TradeTable(new ArrayList<>(merged.values())));
        SculkPact.LOGGER.info("TradeTable loaded: {} entries", merged.size());
    }

    private void parseFile(JsonElement root, Map<ResourceLocation, TradeEntry> out) {
        if (root == null) {
            return;
        }
        if (root.isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray()) {
                parseEntry(el, out);
            }
        } else if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            JsonElement wrapped = obj.get("trades");
            if (wrapped != null && wrapped.isJsonArray()) {
                for (JsonElement el : wrapped.getAsJsonArray()) {
                    parseEntry(el, out);
                }
            } else if (obj.has("id")) {
                parseEntry(obj, out);
            }
        }
    }

    private void parseEntry(JsonElement el, Map<ResourceLocation, TradeEntry> out) {
        if (el == null || !el.isJsonObject()) {
            return;
        }
        JsonObject obj = el.getAsJsonObject();
        try {
            String rawId = optionalString(obj, "id", null);
            if (rawId == null) {
                SculkPact.LOGGER.warn("Skipping trade entry without id");
                return;
            }
            ResourceLocation id = TradeEntry.parseId(rawId);
            int cost = Math.max(0, intField(obj, "cost", 0));

            JsonElement resultEl = obj.get("result");
            if (resultEl == null || !resultEl.isJsonObject()) {
                SculkPact.LOGGER.warn("Skipping trade {} without result", id);
                return;
            }
            JsonObject resultObj = resultEl.getAsJsonObject();
            String rawItemId = optionalString(resultObj, "item", null);
            if (rawItemId == null) {
                SculkPact.LOGGER.warn("Skipping trade {}: missing result.item", id);
                return;
            }
            ResourceLocation itemId = TradeEntry.parseId(rawItemId);
            Item item = BuiltInRegistries.ITEM.get(itemId);
            if (item == Items.AIR) {
                SculkPact.LOGGER.warn("Skipping trade {}: unknown item {}", id, itemId);
                return;
            }
            int count = Math.max(1, intField(resultObj, "count", 1));
            ItemStack result = new ItemStack(item, count);
            int weight = Math.max(1, intField(obj, "weight", 100));

            TradeEntry.Unlock unlock = null;
            JsonElement unlockEl = obj.get("unlock");
            if (unlockEl != null && unlockEl.isJsonObject()) {
                JsonObject unlockObj = unlockEl.getAsJsonObject();
                String type = optionalString(unlockObj, "type", "always");
                int value = intField(unlockObj, "value", 0);
                unlock = new TradeEntry.Unlock(type, value);
            }
            out.put(id, new TradeEntry(id, cost, result, weight, unlock));
        } catch (Exception e) {
            SculkPact.LOGGER.warn("Skipping malformed trade entry", e);
        }
    }

    private static int intField(JsonObject o, String key, int fallback) {
        JsonElement el = o.get(key);
        if (el == null || el.isJsonNull() || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        try {
            return el.getAsInt();
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String optionalString(JsonObject o, String key, String fallback) {
        JsonElement el = o.get(key);
        if (el == null || el.isJsonNull() || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isString()) {
            return fallback;
        }
        return el.getAsString();
    }
}