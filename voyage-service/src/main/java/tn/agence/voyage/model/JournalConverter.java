package tn.agence.voyage.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Enregistre le journal de la saga dans une seule colonne texte (une étape par ligne). */
@Converter
public class JournalConverter implements AttributeConverter<List<String>, String> {
    @Override
    public String convertToDatabaseColumn(List<String> etapes) {
        return String.join("\n", etapes);
    }

    @Override
    public List<String> convertToEntityAttribute(String texte) {
        return texte == null || texte.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(texte.split("\n")));
    }
}
