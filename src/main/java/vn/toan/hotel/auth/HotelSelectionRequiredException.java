package vn.toan.hotel.auth;

import vn.toan.hotel.auth.dto.HotelOption;

import java.util.List;

public class HotelSelectionRequiredException extends RuntimeException {

    private final List<HotelOption> hotels;

    public HotelSelectionRequiredException(List<HotelOption> hotels) {
        super("Hotel selection required", null, false, false);
        this.hotels = List.copyOf(hotels);
    }

    public List<HotelOption> getHotels() {
        return hotels;
    }
}
