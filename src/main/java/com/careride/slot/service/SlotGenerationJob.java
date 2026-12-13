package com.careride.slot.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlotGenerationJob {

    private static final Logger log = LoggerFactory.getLogger(SlotGenerationJob.class);

    private final SlotService slotService;

    @Value("${slot.generation.days-ahead:5}")
    private int daysAhead;

    @Value("${slot.generation.capacity:3}")
    private int capacity;

    @EventListener(ApplicationReadyEvent.class)
    public void generateOnStartup() {
        generateSlots();
    }

    @Scheduled(cron = "${slot.generation.cron:0 5 0 * * *}")
    public void generateDaily() {
        generateSlots();
    }

    private void generateSlots() {
        try {
            slotService.generateUpcomingSlots(daysAhead, capacity);
        } catch (RuntimeException ex) {
            log.error("Slot generation failed", ex);
        }
    }
}
