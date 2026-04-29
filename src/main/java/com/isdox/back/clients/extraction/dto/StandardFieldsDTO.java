package com.isdox.back.clients.extraction.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StandardFieldsDTO(
        ExtractedFieldDTO cnp,
        @JsonProperty("nume_prenume") ExtractedFieldDTO numePrenume,
        @JsonProperty("serie_buletin") ExtractedFieldDTO serieBuletin,
        @JsonProperty("nr_buletin") ExtractedFieldDTO nrBuletin,
        @JsonProperty("eliberat_de") ExtractedFieldDTO eliberatDe,
        ExtractedFieldDTO judet,
        ExtractedFieldDTO localitate,
        ExtractedFieldDTO strada,
        ExtractedFieldDTO numar,
        ExtractedFieldDTO bloc,
        ExtractedFieldDTO scara,
        ExtractedFieldDTO etaj,
        ExtractedFieldDTO apartament,
        @JsonProperty("cod_postal") ExtractedFieldDTO codPostal,
        ExtractedFieldDTO telefon,
        ExtractedFieldDTO email,
        @JsonProperty("nr_document") ExtractedFieldDTO nrDocument,
        @JsonProperty("data_document") ExtractedFieldDTO dataDocument,
        ExtractedFieldDTO cui
) {}
