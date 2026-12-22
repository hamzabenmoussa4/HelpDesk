package com.isga.backend_helpdesk.ticket.dto;

import jakarta.validation.constraints.Size;

public record TraitementRequest(@Size(max = 10000) String compteRendu) {}
