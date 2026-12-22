package com.isga.backend_helpdesk.material.entity;

import com.isga.backend_helpdesk.category.entity.Categorie;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "materiels")
public class Materiel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String nom;
    @Size(max = 500)
    @Column(length = 500)
    private String description;
    @Size(max = 10000)
    @Column(name = "fiche_technique", columnDefinition = "text")
    private String ficheTechnique;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categorie_id", nullable = false)
    private Categorie categorie;
    @Column(name = "image_data", columnDefinition = "bytea")
    private byte[] imageData;
    @Column(name = "image_type", length = 40)
    private String imageType;
    @Column(name = "image_path", length = 250)
    private String imagePath;

    protected Materiel() {}
    public Materiel(String nom, String description, Categorie categorie) {
        this.nom = nom; this.description = description; this.categorie = categorie;
    }
    public Long getId() { return id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getFicheTechnique() { return ficheTechnique; }
    public void setFicheTechnique(String ficheTechnique) { this.ficheTechnique = ficheTechnique; }
    public Categorie getCategorie() { return categorie; }
    public void setCategorie(Categorie categorie) { this.categorie = categorie; }
    public byte[] getImageData() { return imageData; }
    public String getImageType() { return imageType; }
    public String getImagePath() { return imagePath; }
    public void setImage(byte[] data, String type) { imageData = data; imageType = type; imagePath = null; }
    public void setImagePath(String path) { imagePath = path; imageData = null; imageType = null; }
}
