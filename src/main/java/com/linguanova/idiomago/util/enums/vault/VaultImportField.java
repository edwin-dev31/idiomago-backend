package com.linguanova.idiomago.util.enums.vault;

import java.text.Normalizer;
import java.util.*;

public enum VaultImportField {

	SOURCE_TEXT(
			"Palabra", 22, true, true,
			List.of("sourcetext", "source", "original", "word", "palabra", "texto", "term", "termino", "expression", "expresion", "front")
	),
	TRANSLATED_TEXT(
			"Traducción", 28, true, true,
			List.of("translatedtext", "translation", "traduccion", "meaning", "significado", "translated", "back")
	),
	SOURCE_LANGUAGE_CODE(
			"Idioma origen", 15, false, true,
			List.of("sourcelanguagecode", "sourcelang", "sourcelanguage", "idiomaorigen", "origen", "from", "langfrom")
	),
	TARGET_LANGUAGE_CODE(
			"Idioma destino", 16, false, true,
			List.of("targetlanguagecode", "targetlang", "targetlanguage", "idiomadestino", "destino", "to", "langto")
	),
	ITEM_TYPE(
			"Tipo", 14, false, true,
			List.of("itemtype", "type", "tipo")
	),
	CONTEXT_SENTENCE(
			"Ejemplo", 48, false, true,
			List.of("contextsentence", "context", "contexto", "example", "ejemplo", "fraseejemplo", "frasecontexto")
	),
	PERSONAL_NOTE(
			"Nota personal", 28, false, true,
			List.of("personalnote", "note", "nota", "notapersonal", "notes", "notas")
	),
	COLLECTIONS(
			"Grupos", 24, false, true,
			List.of("collections", "collection", "groups", "group", "grupos", "grupo", "colecciones", "coleccion", "tags")
	),
	STUDY_ENABLED(
			"Estudiar", 12, false, true,
			List.of("studyenabled", "study", "estudiar", "practicar", "srs")
	),
	LITERAL_TRANSLATION(
			"Traducción literal", 24, false, false,
			List.of("literaltranslation", "literal", "traduccionliteral")
	),
	USAGE_NOTE(
			"Nota de uso", 28, false, false,
			List.of("usagenote", "usage", "nuance", "notauso", "matiz")
	);

	private static final Map<String, VaultImportField> ALIAS_LOOKUP = buildAliasLookup();

	private final String headerLabel;
	private final int columnWidth;
	private final boolean required;
	private final boolean includedInTemplate;
	private final List<String> aliases;

	VaultImportField(
			String headerLabel,
			int columnWidth,
			boolean required,
			boolean includedInTemplate,
			List<String> aliases) {
		this.headerLabel = headerLabel;
		this.columnWidth = columnWidth;
		this.required = required;
		this.includedInTemplate = includedInTemplate;
		this.aliases = aliases;
	}

	public String getHeaderLabel() {
		return headerLabel;
	}

	public int getColumnWidth() {
		return columnWidth;
	}

	public boolean isRequired() {
		return required;
	}

	public boolean isIncludedInTemplate() {
		return includedInTemplate;
	}

	public static List<VaultImportField> templateFields() {
		return Arrays.stream(values())
				.filter(VaultImportField::isIncludedInTemplate)
				.toList();
	}

	public static Optional<VaultImportField> fromRawName(String rawName) {
		if (rawName == null || rawName.isBlank()) {
			return Optional.empty();
		}
		String normalized = Normalizer.normalize(rawName, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]", "");
		return Optional.ofNullable(ALIAS_LOOKUP.get(normalized));
	}

	private static Map<String, VaultImportField> buildAliasLookup() {
		Map<String, VaultImportField> map = new HashMap<>();
		for (VaultImportField field : values()) {
			for (String alias : field.aliases) {
				map.put(alias, field);
			}
		}
		return Collections.unmodifiableMap(map);
	}
}
