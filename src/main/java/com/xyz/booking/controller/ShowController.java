package com.xyz.booking.controller;

import com.xyz.booking.dto.ShowBrowseResponse;
import com.xyz.booking.service.ShowService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/shows")
public class ShowController {

    private final ShowService showService;

    public ShowController(ShowService showService) {
        this.showService = showService;
    }

    @GetMapping("/browse")
    public ResponseEntity<List<ShowBrowseResponse>> browseShows(
            @RequestParam String city,
            @RequestParam String movieName,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        return ResponseEntity.ok(showService.browseShows(city, movieName, date));
    }
}