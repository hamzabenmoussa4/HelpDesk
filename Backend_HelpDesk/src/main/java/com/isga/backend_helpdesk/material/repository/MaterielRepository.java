package com.isga.backend_helpdesk.material.repository;
import com.isga.backend_helpdesk.material.entity.Materiel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface MaterielRepository extends JpaRepository<Materiel, Long> {
    List<Materiel> findByCategorieIdOrderByNomAsc(Long categorieId);
    boolean existsByCategorieIdAndNomIgnoreCase(Long categorieId, String nom);
    Optional<Materiel> findByCategorieIdAndNomIgnoreCase(Long categorieId, String nom);
    boolean existsByCategorieIdAndNomIgnoreCaseAndIdNot(Long categorieId, String nom, Long id);
}
