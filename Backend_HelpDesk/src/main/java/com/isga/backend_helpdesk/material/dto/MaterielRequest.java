package com.isga.backend_helpdesk.material.dto;
import jakarta.validation.constraints.*;
public record MaterielRequest(
    @NotBlank @Size(max=120) String nom,
    @Size(max=500) String description,
    @Size(max=10000) String ficheTechnique,
    @NotNull Long categorieId,
    @Size(max=2800000) String imageDataUrl,
    Boolean supprimerImage
) {}
