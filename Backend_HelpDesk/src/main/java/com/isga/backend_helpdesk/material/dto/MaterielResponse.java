package com.isga.backend_helpdesk.material.dto;
public record MaterielResponse(Long id, String nom, String description, String ficheTechnique, Long categorieId, String imageUrl) {}
