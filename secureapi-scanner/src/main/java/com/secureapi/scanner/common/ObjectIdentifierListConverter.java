package com.secureapi.scanner.common;

import com.secureapi.scanner.identifier.ObjectIdentifier;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.List;
import tools.jackson.core.type.TypeReference;

@Converter
public class ObjectIdentifierListConverter implements AttributeConverter<List<ObjectIdentifier>, String> {

	private static final TypeReference<List<ObjectIdentifier>> TYPE = new TypeReference<>() {
	};

	@Override
	public String convertToDatabaseColumn(List<ObjectIdentifier> attribute) {
		return Json.write(attribute == null ? List.of() : attribute);
	}

	@Override
	public List<ObjectIdentifier> convertToEntityAttribute(String dbData) {
		return dbData == null || dbData.isBlank() ? List.of() : Json.MAPPER.readValue(dbData, TYPE);
	}
}
