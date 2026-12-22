package com.isga.backend_helpdesk.category.service;

import com.isga.backend_helpdesk.category.dto.CategorieRequest;
import com.isga.backend_helpdesk.category.dto.CategorieResponse;
import com.isga.backend_helpdesk.category.entity.Categorie;
import com.isga.backend_helpdesk.category.repository.CategorieRepository;
import com.isga.backend_helpdesk.common.exception.DuplicateResourceException;
import com.isga.backend_helpdesk.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Base64;
import java.util.Arrays;

/**
 * Étape métier : applique les règles de catégories entre le contrôleur et la base.
 */
@Service
@Transactional(readOnly = true)
public class CategorieService {

    private final CategorieRepository categorieRepository;

    public CategorieService(CategorieRepository categorieRepository) {
        this.categorieRepository = categorieRepository;
    }

    /** Liste les catégories ; le filtre active est facultatif. */
    public List<CategorieResponse> lister(Boolean active) {
        List<Categorie> categories = active == null
                ? categorieRepository.findAllByOrderByNomAsc()
                : categorieRepository.findByActiveOrderByNomAsc(active);
        return categories.stream().map(this::versReponse).toList();
    }

    /** Recherche une catégorie par son identifiant ou signale une 404. */
    public CategorieResponse obtenirParId(Long id) {
        return versReponse(trouverEntite(id));
    }

    /** Valide l'unicité puis crée une catégorie active par défaut. */
    @Transactional
    public CategorieResponse creer(CategorieRequest demande) {
        String nomNormalise = normaliserNom(demande.nom());
        verifierNomDisponible(nomNormalise, null);

        Categorie categorie = new Categorie(nomNormalise, demande.description());
        if (demande.active() != null) {
            categorie.setActive(demande.active());
        }
        appliquerImage(categorie, demande);
        return versReponse(categorieRepository.save(categorie));
    }

    /** Met à jour les champs fournis et conserve l'état actif si celui-ci est omis. */
    @Transactional
    public CategorieResponse modifier(Long id, CategorieRequest demande) {
        Categorie categorie = trouverEntite(id);
        String nomNormalise = normaliserNom(demande.nom());
        verifierNomDisponible(nomNormalise, id);

        categorie.setNom(nomNormalise);
        categorie.setDescription(demande.description());
        if (demande.active() != null) {
            categorie.setActive(demande.active());
        }
        appliquerImage(categorie, demande);
        return versReponse(categorieRepository.save(categorie));
    }

    /** Supprime la catégorie ; PostgreSQL bloque l'action si des tickets l'utilisent. */
    @Transactional
    public void supprimer(Long id) {
        Categorie categorie = trouverEntite(id);
        categorieRepository.delete(categorie);
    }

    /** Charge l'entité à l'intérieur du service pour centraliser le cas 404. */
    private Categorie trouverEntite(Long id) {
        return categorieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucune catégorie ne correspond à l'identifiant " + id + "."));
    }

    /** Empêche les doublons sans différencier les majuscules des minuscules. */
    private void verifierNomDisponible(String nom, Long idExclu) {
        boolean existeDeja = idExclu == null
                ? categorieRepository.existsByNomIgnoreCase(nom)
                : categorieRepository.existsByNomIgnoreCaseAndIdNot(nom, idExclu);
        if (existeDeja) {
            throw new DuplicateResourceException(
                    "Une catégorie portant le nom « " + nom + " » existe déjà.");
        }
    }

    /** Enlève les espaces autour du nom avant validation et sauvegarde. */
    private String normaliserNom(String nom) {
        return nom == null ? null : nom.trim();
    }

    /** Expose uniquement les champs prévus dans la réponse JSON. */
    private CategorieResponse versReponse(Categorie categorie) {
        String imageUrl = categorie.getImageData() != null
                ? "/api/categories/" + categorie.getId() + "/image" : categorie.getImagePath();
        if (imageUrl == null) imageUrl = "/images/categories/generique.svg";
        return new CategorieResponse(
                categorie.getId(), categorie.getNom(), categorie.getDescription(), categorie.isActive(), imageUrl);
    }

    public record ImageCategorie(byte[] data, String type) {}

    public ImageCategorie obtenirImage(Long id) {
        Categorie categorie = trouverEntite(id);
        if (categorie.getImageData() == null) {
            throw new ResourceNotFoundException("Aucune image téléversée pour cette catégorie.");
        }
        return new ImageCategorie(categorie.getImageData(), categorie.getImageType());
    }

    private void appliquerImage(Categorie categorie, CategorieRequest demande) {
        String url = demande.imageDataUrl();
        if (url == null || url.isBlank()) {
            if (Boolean.TRUE.equals(demande.supprimerImage())) categorie.setImagePath(null);
            return;
        }
        String type;
        String prefix;
        if (url.startsWith("data:image/png;base64,")) {
            type = "image/png"; prefix = "data:image/png;base64,";
        } else if (url.startsWith("data:image/jpeg;base64,")) {
            type = "image/jpeg"; prefix = "data:image/jpeg;base64,";
        } else if (url.startsWith("data:image/webp;base64,")) {
            type = "image/webp"; prefix = "data:image/webp;base64,";
        } else {
            throw new IllegalArgumentException("Formats acceptés pour l’image : PNG, JPEG et WebP.");
        }
        byte[] data;
        try {
            data = Base64.getDecoder().decode(url.substring(prefix.length()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("L’image est invalide.");
        }
        if (data.length > 2 * 1024 * 1024 || !signatureValide(data, type)) {
            throw new IllegalArgumentException("L’image doit être valide et ne pas dépasser 2 Mo.");
        }
        categorie.setImage(data, type);
    }

    private boolean signatureValide(byte[] data, String type) {
        if (type.equals("image/png")) return data.length >= 8 && Arrays.equals(
                Arrays.copyOf(data, 8), new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});
        if (type.equals("image/jpeg")) return data.length >= 3
                && data[0] == (byte) 0xff && data[1] == (byte) 0xd8 && data[2] == (byte) 0xff;
        return data.length >= 12 && new String(data, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
                && new String(data, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP");
    }
}
