package com.coolstuff.sand.api;

import com.coolstuff.sand.api.dto.PlaceParticleRequest;
import com.coolstuff.sand.core.Cell;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SimController {

    private final SimulationService service;

    public SimController(SimulationService service) {
        this.service = service;
    }

    @GetMapping("/grid")
    public GridSnapshot grid() {
        return service.snapshot();
    }

    @PostMapping("/particles")
    public ResponseEntity<Void> place(@RequestBody PlaceParticleRequest req) {
        if (req.x() == null || req.y() == null) {
            throw new IllegalArgumentException("x and y are required");
        }
        Cell type = Cell.valueOf(req.type() == null ? "" : req.type().toUpperCase(Locale.ROOT));
        service.placeRequest(req.x(), req.y(), type);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset")
    public ResponseEntity<Void> reset() {
        service.requestReset();
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String badRequest(IllegalArgumentException e) {
        return e.getMessage();
    }
}
