package com.linguanova.idiomago.service.impl;

import com.linguanova.idiomago.persistence.entity.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.UserEntity;
import com.linguanova.idiomago.persistence.repository.ICollectionRepository;
import com.linguanova.idiomago.persistence.repository.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.IUserRepository;
import com.linguanova.idiomago.presentation.dto.vault.BatchImportResultDTO;
import com.linguanova.idiomago.presentation.dto.vault.BatchImportRowErrorDTO;
import com.linguanova.idiomago.presentation.dto.vault.LearningItemDTO;
import com.linguanova.idiomago.util.LearningItemType;
import com.linguanova.idiomago.util.MasteryStatus;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class VaultBatchImportService {

	public static final int MAX_ROWS_PER_IMPORT = 500;
	public static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;

	private static final List<String> GROUP_COLORS = List.of(
			"#0ea5e9", "#10b981", "#f59e0b", "#8b5cf6", "#ec4899", "#ef4444"
	);

	private static final Map<String, String> FIELD_ALIASES = buildFieldAliases();

	private final ILearningItemRepository itemRepository;
	private final ICollectionRepository collectionRepository;
	private final IUserRepository userRepository;
	private final LearningItemService learningItemService;

	public VaultBatchImportService(
			ILearningItemRepository itemRepository,
			ICollectionRepository collectionRepository,
			IUserRepository userRepository,
			LearningItemService learningItemService) {
		this.itemRepository = itemRepository;
		this.collectionRepository = collectionRepository;
		this.userRepository = userRepository;
		this.learningItemService = learningItemService;
	}

	@Transactional
	public BatchImportResultDTO importFile(
			Long userId,
			MultipartFile file,
			String defaultSourceLang,
			String defaultTargetLang,
			boolean defaultStudyEnabled,
			boolean skipDuplicates,
			List<Long> defaultCollectionIds) {

		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Please upload a non-empty Excel (.xlsx or .xls) file");
		}
		if (file.getSize() > MAX_FILE_SIZE_BYTES) {
			throw new IllegalArgumentException("File exceeds maximum allowed size of 5 MB");
		}

		String filename = file.getOriginalFilename() != null ? file.getOriginalFilename().trim().toLowerCase(Locale.ROOT) : "";
		if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls")) {
			throw new IllegalArgumentException("Unsupported file format. Please upload an Excel file (.xlsx or .xls)");
		}

		List<ParsedRow> parsedRows;
		try (InputStream is = file.getInputStream()) {
			parsedRows = parseExcel(is);
		} catch (IllegalArgumentException e) {
			throw e;
		} catch (Exception e) {
			throw new IllegalArgumentException("Could not parse Excel file: " + e.getMessage(), e);
		}

		if (parsedRows.isEmpty()) {
			throw new IllegalArgumentException("The Excel file does not contain any word rows to import");
		}
		if (parsedRows.size() > MAX_ROWS_PER_IMPORT) {
			throw new IllegalArgumentException("Maximum " + MAX_ROWS_PER_IMPORT + " rows allowed per import");
		}

		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

		String safeDefaultSource = normalizeLang(defaultSourceLang, "en");
		String safeDefaultTarget = normalizeLang(defaultTargetLang, "es");

		Set<CollectionEntity> baseCollections = new HashSet<>();
		if (defaultCollectionIds != null && !defaultCollectionIds.isEmpty()) {
			baseCollections.addAll(collectionRepository.findByIdInAndUserId(defaultCollectionIds, userId));
		}

		Map<String, CollectionEntity> userCollectionsByName = new HashMap<>();
		for (CollectionEntity c : collectionRepository.findByUserIdOrderByNameAsc(userId)) {
			userCollectionsByName.put(c.getName().trim().toLowerCase(Locale.ROOT), c);
		}

		Set<String> existingKeys = new HashSet<>();
		if (skipDuplicates) {
			for (Object[] keyParts : itemRepository.findExistingKeysByUserId(userId)) {
				if (keyParts != null && keyParts.length >= 3 && keyParts[0] != null && keyParts[1] != null && keyParts[2] != null) {
					existingKeys.add(buildDedupKey(keyParts[0].toString(), keyParts[1].toString(), keyParts[2].toString()));
				}
			}
		}

		List<LearningItemEntity> toSave = new ArrayList<>();
		List<BatchImportRowErrorDTO> errors = new ArrayList<>();
		List<String> createdCollections = new ArrayList<>();
		int skippedDuplicates = 0;
		LocalDateTime now = LocalDateTime.now();

		for (ParsedRow row : parsedRows) {
			String sourceText = trimToNull(row.values.get("sourceText"));
			String translatedText = trimToNull(row.values.get("translatedText"));

			if (sourceText == null) {
				errors.add(new BatchImportRowErrorDTO(row.rowNumber, "", "Original text (sourceText) is required"));
				continue;
			}
			if (translatedText == null) {
				errors.add(new BatchImportRowErrorDTO(row.rowNumber, sourceText, "Translation (translatedText) is required"));
				continue;
			}

			String sourceLang = normalizeLang(row.values.get("sourceLanguageCode"), safeDefaultSource);
			String targetLang = normalizeLang(row.values.get("targetLanguageCode"), safeDefaultTarget);

			if (sourceLang.length() > 15 || targetLang.length() > 15) {
				errors.add(new BatchImportRowErrorDTO(row.rowNumber, sourceText, "Language code must be at most 15 characters"));
				continue;
			}

			LearningItemType itemType;
			try {
				itemType = resolveItemType(row.values.get("itemType"), sourceText);
			} catch (IllegalArgumentException ex) {
				errors.add(new BatchImportRowErrorDTO(row.rowNumber, sourceText, ex.getMessage()));
				continue;
			}

			String dedupKey = buildDedupKey(sourceText, sourceLang, targetLang);
			if (skipDuplicates && existingKeys.contains(dedupKey)) {
				skippedDuplicates++;
				continue;
			}
			existingKeys.add(dedupKey);

			boolean studyEnabled = resolveBoolean(row.values.get("studyEnabled"), defaultStudyEnabled);

			LearningItemEntity entity = new LearningItemEntity();
			entity.setUser(user);
			entity.setItemType(itemType);
			entity.setSourceLanguageCode(sourceLang);
			entity.setTargetLanguageCode(targetLang);
			entity.setSourceText(sourceText);
			entity.setTranslatedText(translatedText);
			entity.setLiteralTranslation(trimToNull(row.values.get("literalTranslation")));
			entity.setContextSentence(trimToNull(row.values.get("contextSentence")));
			entity.setUsageNote(trimToNull(row.values.get("usageNote")));
			entity.setPersonalNote(trimToNull(row.values.get("personalNote")));
			entity.setStudyEnabled(studyEnabled);
			entity.setMasteryStatus(MasteryStatus.NEW);
			entity.setEaseFactor(2.5);
			entity.setIntervalDays(0);
			entity.setRepetitions(0);
			entity.setLapses(0);
			if (studyEnabled) {
				entity.setNextReviewAt(now);
			}

			Set<CollectionEntity> itemCollections = new HashSet<>(baseCollections);
			String rawCollections = trimToNull(row.values.get("collections"));
			if (rawCollections != null) {
				for (String rawName : rawCollections.split("[,;]")) {
					String cleanName = trimToNull(rawName);
					if (cleanName == null) {
						continue;
					}
					if (cleanName.length() > 100) {
						cleanName = cleanName.substring(0, 100).trim();
					}
					String nameKey = cleanName.toLowerCase(Locale.ROOT);
					CollectionEntity col = userCollectionsByName.get(nameKey);
					if (col == null) {
						col = new CollectionEntity();
						col.setUser(user);
						col.setName(cleanName);
						col.setColor(GROUP_COLORS.get(userCollectionsByName.size() % GROUP_COLORS.size()));
						col = collectionRepository.save(col);
						userCollectionsByName.put(nameKey, col);
						createdCollections.add(col.getName());
					}
					itemCollections.add(col);
				}
			}
			entity.setCollections(itemCollections);
			toSave.add(entity);
		}

		List<LearningItemEntity> savedEntities = toSave.isEmpty()
				? List.of()
				: itemRepository.saveAll(toSave);

		List<LearningItemDTO> savedDtos = savedEntities.stream()
				.map(learningItemService::toDTO)
				.toList();

		BatchImportResultDTO result = new BatchImportResultDTO();
		result.setTotalRows(parsedRows.size());
		result.setImportedCount(savedDtos.size());
		result.setSkippedDuplicatesCount(skippedDuplicates);
		result.setErrorCount(errors.size());
		result.setCreatedCollections(createdCollections);
		result.setErrors(errors);
		result.setItems(savedDtos);
		return result;
	}

	public byte[] generateExcelTemplate() {
		try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			Sheet sheet = workbook.createSheet("Vault Import");

			String[] headers = {
					"Palabra", "Traducción", "Idioma origen", "Idioma destino",
					"Tipo", "Ejemplo", "Nota personal", "Grupos", "Estudiar"
			};

			CellStyle headerStyle = workbook.createCellStyle();
			Font headerFont = workbook.createFont();
			headerFont.setBold(true);
			headerStyle.setFont(headerFont);

			Row headerRow = sheet.createRow(0);
			for (int i = 0; i < headers.length; i++) {
				Cell cell = headerRow.createCell(i);
				cell.setCellValue(headers[i]);
				cell.setCellStyle(headerStyle);
			}

			String[][] samples = {
					{
							"check in",
							"registrarse (vuelo u hotel)",
							"en",
							"es",
							"EXPRESSION",
							"You can check in online 24 hours before your flight.",
							"Útil en aeropuertos",
							"Travel Essentials",
							"true"
					},
					{
							"resilient",
							"resiliente / resistente",
							"en",
							"es",
							"WORD",
							"Our backend stayed resilient under heavy traffic.",
							"Buena palabra para entrevistas",
							"Work, Interviews",
							"true"
					}
			};

			for (int r = 0; r < samples.length; r++) {
				Row row = sheet.createRow(r + 1);
				for (int c = 0; c < samples[r].length; c++) {
					row.createCell(c).setCellValue(samples[r][c]);
				}
			}

			int[] columnWidths = {22, 28, 15, 16, 14, 48, 28, 24, 12};
			for (int i = 0; i < headers.length; i++) {
				sheet.setColumnWidth(i, columnWidths[i] * 256);
			}

			workbook.write(out);
			return out.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException("Failed to generate Excel template", e);
		}
	}

	private List<ParsedRow> parseExcel(InputStream inputStream) throws IOException {
		List<ParsedRow> rows = new ArrayList<>();
		DataFormatter formatter = new DataFormatter();

		try (Workbook workbook = WorkbookFactory.create(inputStream)) {
			if (workbook.getNumberOfSheets() == 0) {
				return rows;
			}
			Sheet sheet = workbook.getSheetAt(0);
			Iterator<Row> rowIterator = sheet.iterator();
			if (!rowIterator.hasNext()) {
				return rows;
			}

			Row headerRow = rowIterator.next();
			Map<Integer, String> columnMapping = new HashMap<>();
			for (Cell cell : headerRow) {
				String rawHeader = formatter.formatCellValue(cell);
				String canonical = mapFieldName(rawHeader);
				if (canonical != null) {
					columnMapping.put(cell.getColumnIndex(), canonical);
				}
			}

			if (!columnMapping.containsValue("sourceText") || !columnMapping.containsValue("translatedText")) {
				throw new IllegalArgumentException(
						"Excel header must include at least 'Palabra' (or 'sourceText'/'original') and 'Traducción' (or 'translatedText')");
			}

			while (rowIterator.hasNext()) {
				Row row = rowIterator.next();
				Map<String, String> values = new HashMap<>();
				boolean hasAnyValue = false;

				for (Map.Entry<Integer, String> entry : columnMapping.entrySet()) {
					Cell cell = row.getCell(entry.getKey(), Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
					if (cell != null) {
						String val = formatter.formatCellValue(cell).trim();
						if (!val.isEmpty()) {
							values.put(entry.getValue(), val);
							hasAnyValue = true;
						}
					}
				}

				if (hasAnyValue) {
					rows.add(new ParsedRow(row.getRowNum() + 1, values));
				}
			}
		}

		return rows;
	}

	private static String mapFieldName(String rawName) {
		if (rawName == null) {
			return null;
		}
		String normalized = Normalizer.normalize(rawName, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]", "");
		return FIELD_ALIASES.get(normalized);
	}

	private static Map<String, String> buildFieldAliases() {
		Map<String, String> map = new HashMap<>();
		for (String k : List.of("sourcetext", "source", "original", "word", "palabra", "texto", "term", "termino", "expression", "expresion", "front")) {
			map.put(k, "sourceText");
		}
		for (String k : List.of("translatedtext", "translation", "traduccion", "meaning", "significado", "translated", "back")) {
			map.put(k, "translatedText");
		}
		for (String k : List.of("sourcelanguagecode", "sourcelang", "sourcelanguage", "idiomaorigen", "origen", "from", "langfrom")) {
			map.put(k, "sourceLanguageCode");
		}
		for (String k : List.of("targetlanguagecode", "targetlang", "targetlanguage", "idiomadestino", "destino", "to", "langto")) {
			map.put(k, "targetLanguageCode");
		}
		for (String k : List.of("itemtype", "type", "tipo")) {
			map.put(k, "itemType");
		}
		for (String k : List.of("literaltranslation", "literal", "traduccionliteral")) {
			map.put(k, "literalTranslation");
		}
		for (String k : List.of("contextsentence", "context", "contexto", "example", "ejemplo", "fraseejemplo", "frasecontexto")) {
			map.put(k, "contextSentence");
		}
		for (String k : List.of("usagenote", "usage", "nuance", "notauso", "matiz")) {
			map.put(k, "usageNote");
		}
		for (String k : List.of("personalnote", "note", "nota", "notapersonal", "notes", "notas")) {
			map.put(k, "personalNote");
		}
		for (String k : List.of("collections", "collection", "groups", "group", "grupos", "grupo", "colecciones", "coleccion", "tags")) {
			map.put(k, "collections");
		}
		for (String k : List.of("studyenabled", "study", "estudiar", "practicar", "srs")) {
			map.put(k, "studyEnabled");
		}
		return map;
	}

	private LearningItemType resolveItemType(String rawType, String sourceText) {
		String trimmed = trimToNull(rawType);
		if (trimmed == null) {
			int words = sourceText.trim().split("\\s+").length;
			if (words >= 4) {
				return LearningItemType.PHRASE;
			}
			if (words >= 2) {
				return LearningItemType.EXPRESSION;
			}
			return LearningItemType.WORD;
		}

		String normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.trim()
				.toUpperCase(Locale.ROOT);
		return switch (normalized) {
			case "WORD", "PALABRA" -> LearningItemType.WORD;
			case "EXPRESSION", "EXPRESION", "IDIOM", "PHRASAL_VERB" -> LearningItemType.EXPRESSION;
			case "PHRASE", "FRASE", "SENTENCE" -> LearningItemType.PHRASE;
			default -> throw new IllegalArgumentException(
					"Invalid itemType '" + trimmed + "'. Use WORD, EXPRESSION or PHRASE");
		};
	}

	private boolean resolveBoolean(String raw, boolean defaultValue) {
		String trimmed = trimToNull(raw);
		if (trimmed == null) {
			return defaultValue;
		}
		String lower = trimmed.toLowerCase(Locale.ROOT);
		if (List.of("true", "1", "yes", "si", "sí", "y", "s").contains(lower)) {
			return true;
		}
		if (List.of("false", "0", "no", "n").contains(lower)) {
			return false;
		}
		return defaultValue;
	}

	private String normalizeLang(String raw, String fallback) {
		String trimmed = trimToNull(raw);
		return (trimmed != null ? trimmed : fallback).toLowerCase(Locale.ROOT);
	}

	private String buildDedupKey(String sourceText, String sourceLang, String targetLang) {
		return sourceText.trim().toLowerCase(Locale.ROOT)
				+ "|" + sourceLang.trim().toLowerCase(Locale.ROOT)
				+ "|" + targetLang.trim().toLowerCase(Locale.ROOT);
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private record ParsedRow(int rowNumber, Map<String, String> values) {}
}
