package com.careride.slot.service;

import com.careride.slot.entity.TimeSlot;
import com.careride.slot.mapper.SlotMapper;
import com.careride.slot.repository.TimeSlotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlotServiceImplTest {

    @Mock
    private TimeSlotRepository timeSlotRepository;
    @Mock
    private SlotMapper slotMapper;

    @InjectMocks
    private SlotServiceImpl service;

    @Test
    void generatesFiveDaysOfPredefinedSlots() {
        when(timeSlotRepository.existsByStartTime(any())).thenReturn(false);

        int created = service.generateUpcomingSlots(5, 3);

        assertThat(created).isEqualTo(30);
        verify(timeSlotRepository, times(30)).save(any(TimeSlot.class));

        ArgumentCaptor<TimeSlot> captor = ArgumentCaptor.forClass(TimeSlot.class);
        verify(timeSlotRepository, atLeastOnce()).save(captor.capture());
        TimeSlot first = captor.getAllValues().get(0);
        assertThat(first.getStartTime()).isEqualTo(LocalDate.now().atTime(6, 0));
        assertThat(first.getEndTime()).isEqualTo(LocalDate.now().atTime(8, 0));
        assertThat(first.getCapacity()).isEqualTo(3);
        assertThat(first.getBookedCount()).isZero();
    }

    @Test
    void skipsSlotsThatAlreadyExist() {
        when(timeSlotRepository.existsByStartTime(any())).thenReturn(true);

        assertThat(service.generateUpcomingSlots(5, 3)).isZero();
        verify(timeSlotRepository, never()).save(any(TimeSlot.class));
    }

    @Test
    void returnsZeroForInvalidInput() {
        assertThat(service.generateUpcomingSlots(0, 3)).isZero();
        assertThat(service.generateUpcomingSlots(5, 0)).isZero();
        verifyNoInteractions(timeSlotRepository);
    }
}
