package com.secureapi.scanner.ownership.declaration;

import com.secureapi.scanner.common.Json;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.List;
import tools.jackson.core.type.TypeReference;

@Converter
public class GrantDeclarationListConverter implements AttributeConverter<List<GrantDeclaration>, String> {

	private static final TypeReference<List<GrantDeclaration>> TYPE = new TypeReference<>() {
	};

	@Override
	public String convertToDatabaseColumn(List<GrantDeclaration> attribute) {
		return Json.write(attribute == null ? List.of() : attribute);
	}

	@Override
	public List<GrantDeclaration> convertToEntityAttribute(String dbData) {
		return dbData == null || dbData.isBlank() ? List.of() : Json.MAPPER.readValue(dbData, TYPE);
	}
}
