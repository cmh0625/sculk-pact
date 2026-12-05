package dev.sculkpact.punish;

import dev.sculkpact.SculkPact;
import dev.sculkpact.SculkPactConfig;
import dev.sculkpact.entity.EchoTrader;

/**
 * 警觉值三档判定状态机（滞回 hysteresis）。
 *
 * <p>按 Alert 与配置阈值（low / mid / high）判定当前档位：NONE / LOW / MID / HIGH。
 * 为避免 Alert 在阈值边界来回抖动导致惩罚反复触发，采用滞回：</p>
 * <ul>
 *   <li><b>升档</b>：Alert 越过目标档阈值即进入（立即响应高警觉振动）。</li>
 *   <li><b>降档</b>：需 Alert 跌到「当前档阈值 − 裕量」以下才退出，
 *       裕量 = max(1.0, 阈值 × 0.15)，从而在边界附近保持稳定。</li>
 * </ul>
 *
 * <p>状态机为每实体一个实例，随 {@link EchoTrader#tick()} 逐 tick 检查。</p>
 */
public class AlertStateMachine {
    /** 当前档位。 */
    public enum Tier {
        NONE, LOW, MID, HIGH
    }

    private Tier current = Tier.NONE;

    /** 当前档位。 */
    public Tier current() {
        return current;
    }

    /**
     * 逐 tick 判定。
     *
     * @param trader 服务端 EchoTrader（读取 Alert）
     * @return 判定后的当前档位
     */
    public Tier tick(EchoTrader trader) {
        return tick(trader.getAlert(), SculkPactConfig.get());
    }

    /** 逐 tick 判定（直接给定 Alert 与配置）。 */
    public Tier tick(float alert, SculkPactConfig cfg) {
        Tier target = rawTier(alert, cfg);
        if (target == current) {
            return current;
        }
        Tier prev = current;
        if (target.ordinal() > current.ordinal()) {
            // 升档：越过阈值即进入。
            current = target;
            if (cfg.debug()) {
                SculkPact.LOGGER.warn("[sculkpact] ALERT TIER UP {} → {} (alert={})", prev, current, alert);
            }
            return current;
        }
        // 降档：需跌破「当前档阈值 − 裕量」才退出，避免边界抖动。
        float threshold = thresholdOf(current, cfg);
        float margin = Math.max(1.0F, threshold * 0.15F);
        if (alert < threshold - margin) {
            current = target;
            if (cfg.debug()) {
                SculkPact.LOGGER.debug("[sculkpact] ALERT TIER DOWN {} → {} (alert={}, margin={})", prev, current, alert, margin);
            }
        }
        return current;
    }

    /** 无滞回的瞬时档位。 */
    private static Tier rawTier(float alert, SculkPactConfig cfg) {
        if (alert >= cfg.thresholdHigh()) {
            return Tier.HIGH;
        }
        if (alert >= cfg.thresholdMid()) {
            return Tier.MID;
        }
        if (alert >= cfg.thresholdLow()) {
            return Tier.LOW;
        }
        return Tier.NONE;
    }

    private static float thresholdOf(Tier tier, SculkPactConfig cfg) {
        return switch (tier) {
            case HIGH -> cfg.thresholdHigh();
            case MID -> cfg.thresholdMid();
            case LOW -> cfg.thresholdLow();
            case NONE -> 0.0F;
        };
    }
}
