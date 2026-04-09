package com.xyz.booking.service;

import com.xyz.booking.dto.UpdateSeatInventoryRequest;
import com.xyz.booking.dto.UpsertShowRequest;
import com.xyz.booking.entity.Seat;
import com.xyz.booking.entity.SeatStatus;
import com.xyz.booking.entity.Show;
import com.xyz.booking.entity.Theatre;
import com.xyz.booking.exception.ResourceNotFoundException;
import com.xyz.booking.repository.SeatRepository;
import com.xyz.booking.repository.ShowRepository;
import com.xyz.booking.repository.TheatreRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TheatreService {

    private final TheatreRepository theatreRepository;
    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;

    public TheatreService(TheatreRepository theatreRepository, ShowRepository showRepository,
                          SeatRepository seatRepository) {
        this.theatreRepository = theatreRepository;
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional
    public Show createShow(Long theatreId, UpsertShowRequest request) {
        Theatre theatre = theatreRepository.findById(theatreId)
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found for id: " + theatreId));

        Show show = new Show();
        show.setMovieName(request.getMovieName());
        show.setCity(request.getCity());
        show.setShowTime(request.getShowTime());
        show.setTheatre(theatre);
        show.setTheatreName(theatre.getName());

        return showRepository.save(show);
    }

    @Transactional
    public Show updateShow(Long showId, UpsertShowRequest request) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found for id: " + showId));

        show.setMovieName(request.getMovieName());
        show.setCity(request.getCity());
        show.setShowTime(request.getShowTime());
        return showRepository.save(show);
    }

    @Transactional
    public void deleteShow(Long showId) {
        if (!showRepository.existsById(showId)) {
            throw new ResourceNotFoundException("Show not found for id: " + showId);
        }
        showRepository.deleteById(showId);
    }

    @Transactional
    public void updateSeatInventory(Long showId, UpdateSeatInventoryRequest request) {
        List<Long> seatIds = request.getSeats().stream().map(UpdateSeatInventoryRequest
                .SeatInventoryItem::getSeatId).toList();
        List<Seat> seats = seatRepository.findSeatsForUpdate(showId, seatIds);

        for (Seat seat : seats) {
            UpdateSeatInventoryRequest.SeatInventoryItem item = request.getSeats().stream()
                    .filter(x -> x.getSeatId().equals(seat.getId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Seat inventory item not found"));

            if (seat.getStatus() == SeatStatus.BOOKED) {
                continue;
            }
            seat.setPrice(BigDecimal.valueOf(item.getPrice()));
        }

        seatRepository.saveAll(seats);
    }
}