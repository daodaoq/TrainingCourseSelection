package cn.xuetu.waitlist.job;

import cn.xuetu.waitlist.service.WaitlistPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class WaitlistMaintenance {
    private static final Logger log = LoggerFactory.getLogger(WaitlistMaintenance.class);
    private final WaitlistPolicy policy;

    public WaitlistMaintenance(WaitlistPolicy policy) {
        this.policy = policy;
    }

    @Scheduled(fixedDelayString = "${app.waitlist-scan-ms:30000}")
    public void refresh() {
        for (long id : policy.activeClassIds()) {
            try {
                policy.maintain(id);
            } catch (Exception e) {
                log.warn("Waitlist refresh failed for class {}", id, e);
            }
        }
    }
}
