package com.xyz.booking.service;

import com.xyz.booking.dto.ShowBrowseResponse;
import com.xyz.booking.entity.Show;
import com.xyz.booking.repository.ShowRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

class ShowServiceTest {

    @Test
    void shouldReturnShowsForCityMovieAndDate() {
        ShowRepository showRepository = Mockito.mock(ShowRepository.class);
        ShowService showService = new ShowService(showRepository);

        Show show = new Show();
        show.setMovieName("Avatar");
        show.setTheatreName("PVR");
        show.setCity("Kolkata");
        show.setShowTime(LocalDateTime.of(2026, 3, 25, 13, 0));

        when(showRepository.findShowsByCityMovieAndDate(anyString(), anyString(), any(), any()))
                .thenReturn(List.of(show));

        List<ShowBrowseResponse> result = showService.browseShows("Kolkata", "Avatar", LocalDate.of(2026, 3, 25));

        assertEquals(1, result.size());
        assertEquals("Avatar", result.get(0).getMovieName());
        assertEquals("PVR", result.get(0).getTheatreName());
    }
}