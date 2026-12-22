package com.isga.backend_helpdesk.material.service;

import com.isga.backend_helpdesk.category.repository.CategorieRepository;
import com.isga.backend_helpdesk.common.exception.ResourceNotFoundException;
import com.isga.backend_helpdesk.material.dto.*;
import com.isga.backend_helpdesk.material.entity.Materiel;
import com.isga.backend_helpdesk.material.repository.MaterielRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class MaterielService {
    private final MaterielRepository materiels;
    private final CategorieRepository categories;
    public MaterielService(MaterielRepository materiels, CategorieRepository categories) {
        this.materiels = materiels; this.categories = categories;
    }
    public List<MaterielResponse> lister(Long categorieId) {
        if (!categories.existsById(categorieId)) throw new ResourceNotFoundException("Catégorie introuvable.");
        return materiels.findByCategorieIdOrderByNomAsc(categorieId).stream().map(this::dto).toList();
    }
    @Transactional
    public MaterielResponse creer(MaterielRequest d) {
        var c = categories.findById(d.categorieId()).orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable."));
        var m = new Materiel(d.nom().trim(), d.description(), c);
        m.setFicheTechnique(d.ficheTechnique());
        image(m, d);
        return dto(materiels.save(m));
    }
    @Transactional
    public MaterielResponse modifier(Long id, MaterielRequest d) {
        var m = materiels.findById(id).orElseThrow(() -> new ResourceNotFoundException("Matériel introuvable."));
        var c = categories.findById(d.categorieId()).orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable."));
        m.setNom(d.nom().trim()); m.setDescription(d.description()); m.setFicheTechnique(d.ficheTechnique()); m.setCategorie(c);
        image(m, d);
        return dto(materiels.save(m));
    }
    @Transactional
    public void supprimer(Long id) {
        var m = materiels.findById(id).orElseThrow(() -> new ResourceNotFoundException("Matériel introuvable."));
        materiels.delete(m);
    }
    public record Image(byte[] data, String type) {}
    public Image image(Long id) {
        var m = materiels.findById(id).orElseThrow(() -> new ResourceNotFoundException("Matériel introuvable."));
        if (m.getImageData() == null) throw new ResourceNotFoundException("Image du matériel introuvable.");
        return new Image(m.getImageData(), m.getImageType());
    }
    private void image(Materiel m, MaterielRequest d) {
        if (d.imageDataUrl() == null || d.imageDataUrl().isBlank()) {
            if (Boolean.TRUE.equals(d.supprimerImage())) m.setImagePath("/images/materiels/generique.svg");
            return;
        }
        String prefix, type;
        if (d.imageDataUrl().startsWith("data:image/png;base64,")) { prefix="data:image/png;base64,"; type="image/png"; }
        else if (d.imageDataUrl().startsWith("data:image/jpeg;base64,")) { prefix="data:image/jpeg;base64,"; type="image/jpeg"; }
        else if (d.imageDataUrl().startsWith("data:image/webp;base64,")) { prefix="data:image/webp;base64,"; type="image/webp"; }
        else throw new IllegalArgumentException("Formats acceptés : PNG, JPEG et WebP.");
        byte[] bytes;
        try { bytes = Base64.getDecoder().decode(d.imageDataUrl().substring(prefix.length())); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Image invalide."); }
        boolean valide = type.equals("image/png")
                ? bytes.length >= 8 && Arrays.equals(Arrays.copyOf(bytes,8), new byte[]{(byte)137,80,78,71,13,10,26,10})
                : type.equals("image/jpeg")
                    ? bytes.length >= 3 && bytes[0] == (byte)255 && bytes[1] == (byte)216 && bytes[2] == (byte)255
                    : bytes.length >= 12 && new String(bytes,0,4,java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
                        && new String(bytes,8,4,java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP");
        if (!valide || bytes.length > 2 * 1024 * 1024) throw new IllegalArgumentException("Image invalide ou supérieure à 2 Mo.");
        m.setImage(bytes, type);
    }
    private MaterielResponse dto(Materiel m) {
        String url = m.getImageData() != null ? "/api/materiels/" + m.getId() + "/image" : m.getImagePath();
        return new MaterielResponse(m.getId(), m.getNom(), m.getDescription(), m.getFicheTechnique(), m.getCategorie().getId(),
                url == null ? "/images/materiels/generique.svg" : url);
    }
}
