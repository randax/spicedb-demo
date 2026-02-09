package com.gitty.git.entity.converter;

import com.gitty.git.entity.RepositoryVisibility;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RepositoryVisibilityConverter implements AttributeConverter<RepositoryVisibility, String> {

    @Override
    public String convertToDatabaseColumn(RepositoryVisibility attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public RepositoryVisibility convertToEntityAttribute(String dbData) {
        return dbData == null ? null : RepositoryVisibility.fromValue(dbData);
    }
}
