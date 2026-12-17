package vn.toan.hotel.auth.dto;

import java.util.List;

public record MeResponse(long userId, long hotelId, List<String> roles) {
}
