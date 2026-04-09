package com.xyz.booking.service;

import com.xyz.booking.dto.ShowBrowseResponse;
import com.xyz.booking.entity.Show;
import com.xyz.booking.repository.ShowRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class ShowService {

    private final ShowRepository showRepository;

    public ShowService(ShowRepository showRepository) {
        this.showRepository = showRepository;
    }

    public List<ShowBrowseResponse> browseShows(String city, String movieName, LocalDate date) {
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.atTime(LocalTime.MAX);

        List<Show> shows = showRepository.findShowsByCityMovieAndDate(city, movieName, startOfDay, endOfDay);

        return shows.stream()
                .map(show -> new ShowBrowseResponse(
                        show.getId(),
                        show.getMovieName(),
                        show.getTheatreName(),
                        show.getCity(),
                        show.getShowTime()
                ))
                .toList();
    }
}