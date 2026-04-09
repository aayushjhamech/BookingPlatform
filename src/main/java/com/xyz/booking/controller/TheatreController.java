package com.xyz.booking.controller;

import com.xyz.booking.dto.UpdateSeatInventoryRequest;
import com.xyz.booking.dto.UpsertShowRequest;
import com.xyz.booking.entity.Show;
import com.xyz.booking.service.TheatreService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/theatres")
public class TheatreController {

    private final TheatreService theatreService;

    public TheatreController(TheatreService theatreService) {
        this.theatreService = theatreService;
    }

    @PostMapping("/{theatreId}/shows")
    public ResponseEntity<Show> createShow(@PathVariable Long theatreId,
                                           @RequestBody UpsertShowRequest request) {
        return ResponseEntity.ok(theatreService.createShow(theatreId, request));
    }

    @PutMapping("/shows/{showId}")
    public ResponseEntity<Show> updateShow(@PathVariable Long showId,
                                           @RequestBody UpsertShowRequest request) {
        return ResponseEntity.ok(theatreService.updateShow(showId, request));
    }

    @DeleteMapping("/shows/{showId}")
    public ResponseEntity<Void> deleteShow(@PathVariable Long showId) {
        theatreService.deleteShow(showId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/shows/{showId}/seats")
    public ResponseEntity<Void> updateSeatInventory(@PathVariable Long showId,
                                                    @RequestBody UpdateSeatInventoryRequest request) {
        theatreService.updateSeatInventory(showId, request);
        return ResponseEntity.noContent().build();
    }
}