package com.careride.slot.service;

import com.careride.slot.dto.SlotResponse;
import com.careride.slot.entity.TimeSlot;
import com.careride.slot.mapper.SlotMapper;
import com.careride.slot.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SlotServiceImpl implements SlotService {

    private static final Logger log = LoggerFactory.getLogger(SlotServiceImpl.class);
    private static final int[] WINDOW_START_MINUTES = {360, 480, 600, 720, 840, 960};
    private static final int WINDOW_DURATION_MINUTES = 120;

    private final TimeSlotRepository timeSlotRepository;
    private final SlotMapper slotMapper;

    @Override
    @Transactional(readOnly = true)
    public List<SlotResponse> getAvailableSlots(LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
        return timeSlotRepository.findAvailableSlots(dayStart, dayEnd, LocalDateTime.now()).stream()
                .map(slotMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public int generateUpcomingSlots(int daysAhead, int capacity) {
        if (daysAhead <= 0 || capacity <= 0) {
            return 0;
        }

        LocalDate today = LocalDate.now();
        int created = 0;
        for (int dayOffset = 0; dayOffset < daysAhead; dayOffset++) {
            LocalDateTime dayStart = today.plusDays(dayOffset).atStartOfDay();
            for (int startMinutes : WINDOW_START_MINUTES) {
                LocalDateTime start = dayStart.plusMinutes(startMinutes);
                if (timeSlotRepository.existsByStartTime(start)) {
                    continue;
                }
                timeSlotRepository.save(TimeSlot.builder()
                        .startTime(start)
                        .endTime(start.plusMinutes(WINDOW_DURATION_MINUTES))
                        .capacity(capacity)
                        .build());
                created++;
            }
        }

        log.info("Generated {} slot(s) for the next {} day(s) at capacity {}", created, daysAhead, capacity);
        return created;
    }
}
