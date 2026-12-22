package com.isga.backend_helpdesk.category;

import com.isga.backend_helpdesk.category.dto.CategorieRequest;
import com.isga.backend_helpdesk.category.entity.Categorie;
import com.isga.backend_helpdesk.category.repository.CategorieRepository;
import com.isga.backend_helpdesk.category.service.CategorieService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CategorieServiceTest {
    private final CategorieRepository repository = mock(CategorieRepository.class);
    private final CategorieService service = new CategorieService(repository);

    @Test
    void enregistreUneImagePng() {
        String png = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/aXcAAAAASUVORK5CYII=";
        when(repository.save(any(Categorie.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service.creer(new CategorieRequest("Test", "Description", true, png, false));
        var captor = ArgumentCaptor.forClass(Categorie.class);
        verify(repository).save(captor.capture());
        assertEquals("image/png", captor.getValue().getImageType());
        assertTrue(captor.getValue().getImageData().length > 8);
    }

    @Test
    void refuseUneImageDontLeContenuNeCorrespondPasAuFormat() {
        var demande = new CategorieRequest("Test", "", true, "data:image/png;base64,SGVsbG8=", false);
        assertThrows(IllegalArgumentException.class, () -> service.creer(demande));
        verify(repository, never()).save(any());
    }

    @Test
    void utiliseUneImageParDefautSansTeleversement() {
        when(repository.save(any(Categorie.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var resultat = service.creer(new CategorieRequest("Test", "", true, null, false));
        assertEquals("/images/categories/generique.svg", resultat.imageUrl());
    }
}
