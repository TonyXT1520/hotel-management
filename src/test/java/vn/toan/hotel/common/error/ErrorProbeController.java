package vn.toan.hotel.common.error;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test/errors")
public class ErrorProbeController {
    @GetMapping("/not-found")
    public void notFound() {
        throw new ResourceNotFoundException("Phòng", 5);
    }

    @GetMapping("/boom")
    public void boom() {
        throw new IllegalStateException("bi-mat-123");
    }
}
