package com.xyz.booking.dto;

import java.time.LocalDateTime;
import lombok.*;

@Data
@Builder
public class ShowBrowseResponse {

    private Long showId;
    private String movieName;
    private String theatreName;
    private String city;
    private LocalDateTime showTime;

    public ShowBrowseResponse(Long showId, String movieName, String theatreName, String city, LocalDateTime showTime) {
        this.showId = showId;
        this.movieName = movieName;
        this.theatreName = theatreName;
        this.city = city;
        this.showTime = showTime;
    }
}