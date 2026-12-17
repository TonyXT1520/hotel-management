package vn.toan.hotel.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String identifier,
        @NotBlank String password,
        Long hotelId) {

    @Override
    public String toString() {
        return "LoginRequest[identifier=" + identifier + ", password=***, hotelId=" + hotelId + "]";
    }
}
