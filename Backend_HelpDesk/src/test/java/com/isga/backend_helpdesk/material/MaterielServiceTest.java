package com.isga.backend_helpdesk.material;

import com.isga.backend_helpdesk.category.entity.Categorie;
import com.isga.backend_helpdesk.category.repository.CategorieRepository;
import com.isga.backend_helpdesk.material.dto.MaterielRequest;
import com.isga.backend_helpdesk.material.entity.Materiel;
import com.isga.backend_helpdesk.material.repository.MaterielRepository;
import com.isga.backend_helpdesk.material.service.MaterielService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MaterielServiceTest {
    private final MaterielRepository materiels = mock(MaterielRepository.class);
    private final CategorieRepository categories = mock(CategorieRepository.class);
    private final MaterielService service = new MaterielService(materiels, categories);
    private final Categorie categorie = mock(Categorie.class);

    @BeforeEach
    void preparer() {
        when(categorie.getId()).thenReturn(4L);
        when(categorie.getNom()).thenReturn("Matériel informatique");
    }

    @Test
    void creeUnMaterielAvecSaFicheTechniqueEtImageParDefaut() {
        when(categories.findById(4L)).thenReturn(Optional.of(categorie));
        when(materiels.save(any(Materiel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var resultat = service.creer(new MaterielRequest("  Portable  ", "Poste utilisateur", "RAM 16 Go; SSD 512 Go", 4L, null, false));

        assertEquals("Portable", resultat.nom());
        assertEquals("RAM 16 Go; SSD 512 Go", resultat.ficheTechnique());
        assertEquals(4L, resultat.categorieId());
        assertEquals("/images/materiels/generique.svg", resultat.imageUrl());
        verify(materiels).save(any(Materiel.class));
    }

    @Test
    void refuseUneImageQuiNeCorrespondPasAuFormatAnnonce() {
        when(categories.findById(4L)).thenReturn(Optional.of(categorie));
        var demande = new MaterielRequest("Portable", "", "", 4L, "data:image/png;base64,SGVsbG8=", false);

        assertThrows(IllegalArgumentException.class, () -> service.creer(demande));
        verify(materiels, never()).save(any());
    }

    @Test
    void modifieNomCategorieEtFicheTechnique() {
        var existant = new Materiel("Ancien", "Description", categorie);
        var nouvelleCategorie = mock(Categorie.class);
        when(nouvelleCategorie.getId()).thenReturn(8L);
        when(materiels.findById(12L)).thenReturn(Optional.of(existant));
        when(categories.findById(8L)).thenReturn(Optional.of(nouvelleCategorie));
        when(materiels.save(existant)).thenReturn(existant);

        var resultat = service.modifier(12L, new MaterielRequest("Ecran", "Ecran de test", "27 pouces; QHD", 8L, null, false));

        assertEquals("Ecran", resultat.nom());
        assertEquals("27 pouces; QHD", resultat.ficheTechnique());
        assertEquals(8L, resultat.categorieId());
        verify(materiels).save(existant);
    }

    @Test
    void listeUniquementLesMaterielsDeLaCategorieDemandee() {
        when(categories.existsById(4L)).thenReturn(true);
        var materiel = new Materiel("Portable", "", categorie);
        when(materiels.findByCategorieIdOrderByNomAsc(4L)).thenReturn(List.of(materiel));

        var resultat = service.lister(4L);

        assertEquals(1, resultat.size());
        assertEquals(4L, resultat.getFirst().categorieId());
    }

    @Test
    void supprimeLeMaterielDemande() {
        var materiel = new Materiel("Portable", "", categorie);
        when(materiels.findById(12L)).thenReturn(Optional.of(materiel));

        service.supprimer(12L);

        verify(materiels).delete(materiel);
    }
}
