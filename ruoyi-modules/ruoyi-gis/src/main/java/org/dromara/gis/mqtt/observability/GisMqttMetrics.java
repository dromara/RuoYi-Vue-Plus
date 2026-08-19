package org.dromara.gis.mqtt.observability;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.atomic.LongAdder;

/**
 * GIS MQTT接入关键运行计数器。
 *
 * @author Liu Hao
 */
@Component
public class GisMqttMetrics {
    private final LongAdder received = new LongAdder();
    private final LongAdder parsed = new LongAdder();
    private final LongAdder rejected = new LongAdder();
    private final LongAdder duplicate = new LongAdder();
    private final LongAdder published = new LongAdder();
    private final LongAdder replied = new LongAdder();
    private final LongAdder retried = new LongAdder();
    private final LongAdder timedOut = new LongAdder();

    public void received() { received.increment(); }
    public void parsed() { parsed.increment(); }
    public void rejected() { rejected.increment(); }
    public void duplicate() { duplicate.increment(); }
    public void published() { published.increment(); }
    public void replied() { replied.increment(); }
    public void retried() { retried.increment(); }
    public void timedOut() { timedOut.increment(); }

    /** 返回当前进程内的计数快照。 */
    public Map<String, Long> snapshot() {
        return Map.of(
            "received", received.sum(),
            "parsed", parsed.sum(),
            "rejected", rejected.sum(),
            "duplicate", duplicate.sum(),
            "published", published.sum(),
            "replied", replied.sum(),
            "retried", retried.sum(),
            "timedOut", timedOut.sum()
        );
    }
}
