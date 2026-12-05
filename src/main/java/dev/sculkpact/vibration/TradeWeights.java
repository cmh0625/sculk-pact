package dev.sculkpact.vibration;

import dev.sculkpact.SculkPact;
import dev.sculkpact.trade.TradeEntry;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * GameEvent 权重表运行时容器（数据驱动）。
 *
 * <p>数据来源：{@code data/sculkpact/game_event_weights/*.json}，键为 GameEvent 的注册 id
 * 字符串（如 {@code minecraft:step}），值为 {@code {"echo": int, "alert": int, "priority": int}}。
 * 不可识别事件（未在表中）返回 0，绝不猜测。</p>
 */
public final class TradeWeights {
    private static final Gson GSON = new Gson();
    private static final String DIRECTORY = "game_event_weights";

    /** 权重条目。echo 为回声值增量，alert 为警觉值增量。 */
    public record Weight(int echo, int alert, int priority) {
    }

    private static volatile Map<String, Weight> weights = Map.of();

    private TradeWeights() {
    }

    /** 当前权重表（只读快照）。 */
    public static Map<String, Weight> all() {
        return weights;
    }

    public static int echoFor(String eventId) {
        Weight w = weights.get(eventId);
        return w == null ? 0 : Math.max(0, w.echo());
    }

    public static int alertFor(String eventId) {
        Weight w = weights.get(eventId);
        return w == null ? 0 : Math.max(0, w.alert());
    }

    public static int priorityFor(String eventId) {
        Weight w = weights.get(eventId);
        return w == null ? 0 : w.priority();
    }

    /** 注册资源重载监听（服务端数据包）。在 onInitialize 调用。 */
    public static void init() {
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new Loader());
        SculkPact.LOGGER.info("TradeWeights reload listener registered");
    }

    /** 立即（同步）重扫权重表，供 /sculkpact reload 使用。 */
    public static void reloadNow(ResourceManager manager) {
        Map<ResourceLocation, JsonElement> map = new HashMap<>();
        SimpleJsonResourceReloadListener.scanDirectory(manager, DIRECTORY, GSON, map);
        acceptJson(map);
        SculkPact.LOGGER.info("TradeWeights reloaded: {} entries", weights.size());
    }

    static void acceptJson(Map<ResourceLocation, JsonElement> object) {
        Map<String, Weight> temp = new LinkedHashMap<>();
        // 排序后合并：同名文件/同 id 后者覆盖前者，保证确定性。
        object.keySet().stream()
                .sorted(java.util.Comparator.comparing(ResourceLocation::toString))
                .forEach(key -> parseFile(object.get(key), temp));
        weights = Map.copyOf(temp);
    }

    private static void parseFile(JsonElement root, Map<String, Weight> out) {
        if (root == null) {
            return;
        }
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            // 允许 {"weights": { ... }} 包装形态。
            JsonElement wrapped = obj.get("weights");
            if (wrapped != null && wrapped.isJsonObject()) {
                parseMembers(wrapped.getAsJsonObject(), out);
                return;
            }
            parseMembers(obj, out);
        } else if (root.isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray()) {
                parseEntry(el, out);
            }
        }
    }

    private static void parseMembers(JsonObject obj, Map<String, Weight> out) {
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            JsonElement value = entry.getValue();
            if (value != null && value.isJsonObject()) {
                put(entry.getKey(), value.getAsJsonObject(), out);
            }
        }
    }

    private static void parseEntry(JsonElement el, Map<String, Weight> out) {
        if (el == null || !el.isJsonObject()) {
            return;
        }
        JsonObject obj = el.getAsJsonObject();
        String id = optionalString(obj, "id", optionalString(obj, "event", null));
        if (id != null) {
            put(id, obj, out);
        }
    }

    private static void put(String rawId, JsonObject obj, Map<String, Weight> out) {
        try {
            String id = TradeEntry.normalizeEventId(rawId);
            int echo = intField(obj, "echo", 0);
            int alert = intField(obj, "alert", 0);
            int priority = intField(obj, "priority", 0);
            if (echo < 0) {
                echo = 0;
            }
            if (alert < 0) {
                alert = 0;
            }
            out.put(id, new Weight(echo, alert, priority));
        } catch (Exception e) {
            SculkPact.LOGGER.warn("Skipping malformed weight entry {}", rawId, e);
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

    /** 资源重载监听器（SimpleJsonResourceReloadListener + Fabric 可识别 id）。 */
    private static final class Loader extends SimpleJsonResourceReloadListener
            implements IdentifiableResourceReloadListener {
        private Loader() {
            super(GSON, DIRECTORY);
        }

        @Override
        public ResourceLocation getFabricId() {
            return ResourceLocation.fromNamespaceAndPath(SculkPact.MOD_ID, "game_event_weights");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> object, ResourceManager manager,
                             ProfilerFiller profiler) {
            acceptJson(object);
            SculkPact.LOGGER.info("TradeWeights loaded: {} entries", weights.size());
        }
    }
}