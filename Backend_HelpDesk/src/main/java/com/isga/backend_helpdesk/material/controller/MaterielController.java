package com.isga.backend_helpdesk.material.controller;
import com.isga.backend_helpdesk.material.dto.*;
import com.isga.backend_helpdesk.material.service.MaterielService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/materiels")
public class MaterielController {
    private final MaterielService service;
    public MaterielController(MaterielService service) { this.service = service; }
    @GetMapping public List<MaterielResponse> lister(@RequestParam Long categorieId) { return service.lister(categorieId); }
    @PostMapping public MaterielResponse creer(@Valid @RequestBody MaterielRequest d) { return service.creer(d); }
    @PutMapping("/{id}") public MaterielResponse modifier(@PathVariable Long id, @Valid @RequestBody MaterielRequest d) { return service.modifier(id,d); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> supprimer(@PathVariable Long id) { service.supprimer(id); return ResponseEntity.noContent().build(); }
    @GetMapping("/{id}/image") public ResponseEntity<byte[]> image(@PathVariable Long id) {
        var i = service.image(id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff")
                .contentType(MediaType.parseMediaType(i.type())).body(i.data());
    }
}
