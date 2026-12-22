package com.isga.backend_helpdesk.seed;

import com.isga.backend_helpdesk.category.entity.Categorie;
import com.isga.backend_helpdesk.category.repository.CategorieRepository;
import com.isga.backend_helpdesk.user.repository.UtilisateurRepository;
import com.isga.backend_helpdesk.user.entity.Utilisateur;
import com.isga.backend_helpdesk.material.repository.MaterielRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DemoDataSeederTest {
    private final CategorieRepository categories = mock(CategorieRepository.class);
    private final UtilisateurRepository utilisateurs = mock(UtilisateurRepository.class);
    private final DemoDataSeeder seeder = new DemoDataSeeder(categories, utilisateurs, mock(MaterielRepository.class));

    @Test
    void creeLesDonneesManquantes() {
        when(categories.findByNomIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(categories.save(any(Categorie.class))).thenAnswer(invocation -> invocation.getArgument(0));
        seeder.run(null);
        verify(categories, times(8)).save(any(Categorie.class));
        verify(utilisateurs, times(6)).save(any(Utilisateur.class));
    }

    @Test
    void conserveLesDonneesExistantes() {
        var categorie = new Categorie("Existante", "");
        categorie.setImagePath("/images/categories/generique.svg");
        when(categories.findByNomIgnoreCase(anyString())).thenReturn(Optional.of(categorie));
        when(utilisateurs.existsByEmailIgnoreCase(anyString())).thenReturn(true);
        seeder.run(null);
        verify(categories, never()).save(any());
        verify(utilisateurs, never()).save(any());
    }
}
