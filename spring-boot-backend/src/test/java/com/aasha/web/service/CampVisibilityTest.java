package com.aasha.web.service;

import com.aasha.web.entity.Camp;
import com.aasha.web.repository.CampRepository;
import com.aasha.web.repository.NormalRecordRepository;
import com.aasha.web.repository.CriticalRecordRepository;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class CampVisibilityTest {
    @Test void publicWebsiteSearchExcludesInactiveCamps() {
        CampRepository camps = mock(CampRepository.class);
        Camp active = new Camp(); active.setId("active"); active.setActive(true);
        Camp hidden = new Camp(); hidden.setId("inactive"); hidden.setActive(false);
        when(camps.search("school")).thenReturn(List.of(active, hidden));
        RecordService service = new RecordService(mock(NormalRecordRepository.class),
                mock(CriticalRecordRepository.class), camps);
        assertEquals(List.of(active), service.searchCamps("school"));
    }
}
