package com.moedtfs.backend.controller;

import com.moedtfs.backend.entity.Office;
import com.moedtfs.backend.service.OfficeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/offices")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class OfficeController {
    private final OfficeService officeService;

    @GetMapping
    public ResponseEntity<List<Office>> getAllOffices() {
        return ResponseEntity.ok(officeService.getAllOffices());
    }

    @PostMapping
    public ResponseEntity<Office> createOffice(@RequestBody Office office) {
        return ResponseEntity.ok(officeService.saveOffice(office));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Office> updateOffice(@PathVariable String id, @RequestBody Office office) {
        office.setId(id);
        return ResponseEntity.ok(officeService.saveOffice(office));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOffice(@PathVariable String id) {
        officeService.deleteOffice(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Office> getOfficeById(@PathVariable String id) {
        return ResponseEntity.ok(officeService.getOfficeById(id));
    }
}
