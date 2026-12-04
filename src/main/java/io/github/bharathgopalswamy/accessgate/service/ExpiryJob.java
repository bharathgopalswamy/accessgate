package io.github.bharathgopalswamy.accessgate.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Nightly trigger for {@link ExpiryService}. Kept in its own class so the call goes through
 * Spring's transactional proxy (a method calling another method in the same class would skip it).
 */
@Component
public class ExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(ExpiryJob.class);

    private final ExpiryService expiry;

    public ExpiryJob(ExpiryService expiry) {
        this.expiry = expiry;
    }

    @Scheduled(cron = "${accessgate.expiry.cron}", zone = "${accessgate.zone}")
    public void run() {
        int removed = expiry.expireDue();
        log.info("Expiry job removed {} expired grant(s)", removed);
    }
}
