package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.persistence.repository.vault.ICollectionRepository;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.presentation.dto.vault.BatchImportResultDTO;
import com.linguanova.idiomago.presentation.dto.vault.BatchImportRowErrorDTO;
import com.linguanova.idiomago.presentation.dto.vault.LearningItemDTO;
import com.linguanova.idiomago.util.constants.LanguageDefaults;
import com.linguanova.idiomago.util.constants.SrsDefaults;
import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.enums.vault.VaultImportField;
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

	private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".xlsx", ".xls");
	private static final Set<String> TRUTHY_VALUES = Set.of("true", "1", "yes", "si", "sí", "y", "s");
	private static final Set<String> FALSY_VALUES = Set.of("false", "0", "no", "n");
	private static final String TEMPLATE_SHEET_NAME = "Vault Import";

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

		validateFile(file);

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

		String safeDefaultSource = normalizeLang(defaultSourceLang, LanguageDefaults.DEFAULT_SOURCE_LANGUAGE);
		String safeDefaultTarget = normalizeLang(defaultTargetLang, LanguageDefaults.DEFAULT_TARGET_LANGUAGE);

		Set<CollectionEntity> baseCollections = new HashSet<>();
		if (defaultCollectionIds != null && !defaultCollectionIds.isEmpty()) {
			baseCollections.addAll(collectionRepository.findByIdInAndUserId(defaultCollectionIds, userId));
		}

		Map<String, CollectionEntity> userCollectionsByName = new HashMap<>();
		for (CollectionEntity c : collectionRepository.findByUserIdOrderByNameAsc(userId)) {
			userCollectionsByName.put(c.getName().trim().toLowerCase(Locale.ROOT), c);
		}

		Set<String> existingKeys = loadExistingDedupKeys(userId, skipDuplicates);

		List<LearningItemEntity> toSave = new ArrayList<>();
		List<BatchImportRowErrorDTO> errors = new ArrayList<>();
		List<String> createdCollections = new ArrayList<>();
		int skippedDuplicates = 0;
		LocalDateTime now = LocalDateTime.now();

		for (ParsedRow row : parsedRows) {
			String sourceText = trimToNull(row.values.get(VaultImportField.SOURCE_TEXT));
			String translatedText = trimToNull(row.values.get(VaultImportField.TRANSLATED_TEXT));

			if (sourceText == null) {
				errors.add(new BatchImportRowErrorDTO(row.rowNumber, "", "Original text (Palabra) is required"));
				continue;
			}
			if (translatedText == null) {
				errors.add(new BatchImportRowErrorDTO(row.rowNumber, sourceText, "Translation (Traducción) is required"));
				continue;
			}

			String sourceLang = normalizeLang(row.values.get(VaultImportField.SOURCE_LANGUAGE_CODE), safeDefaultSource);
			String targetLang = normalizeLang(row.values.get(VaultImportField.TARGET_LANGUAGE_CODE), safeDefaultTarget);

			if (sourceLang.length() > LanguageDefaults.MAX_LANGUAGE_CODE_LENGTH
					|| targetLang.length() > LanguageDefaults.MAX_LANGUAGE_CODE_LENGTH) {
				errors.add(new BatchImportRowErrorDTO(
						row.rowNumber,
						sourceText,
						"Language code must be at most " + LanguageDefaults.MAX_LANGUAGE_CODE_LENGTH + " characters"
				));
				continue;
			}

			LearningItemType itemType;
			try {
				itemType = resolveItemType(row.values.get(VaultImportField.ITEM_TYPE), sourceText);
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

			boolean studyEnabled = resolveBoolean(row.values.get(VaultImportField.STUDY_ENABLED), defaultStudyEnabled);

			LearningItemEntity entity = new LearningItemEntity();
			entity.setUser(user);
			entity.setItemType(itemType);
			entity.setSourceLanguageCode(sourceLang);
			entity.setTargetLanguageCode(targetLang);
			entity.setSourceText(sourceText);
			entity.setTranslatedText(translatedText);
			entity.setLiteralTranslation(trimToNull(row.values.get(VaultImportField.LITERAL_TRANSLATION)));
			entity.setContextSentence(trimToNull(row.values.get(VaultImportField.CONTEXT_SENTENCE)));
			entity.setUsageNote(trimToNull(row.values.get(VaultImportField.USAGE_NOTE)));
			entity.setPersonalNote(trimToNull(row.values.get(VaultImportField.PERSONAL_NOTE)));
			entity.setStudyEnabled(studyEnabled);
			entity.setMasteryStatus(MasteryStatus.NEW);
			entity.setEaseFactor(SrsDefaults.INITIAL_EASE_FACTOR);
			entity.setIntervalDays(SrsDefaults.INITIAL_INTERVAL_DAYS);
			entity.setRepetitions(SrsDefaults.INITIAL_REPETITIONS);
			entity.setLapses(SrsDefaults.INITIAL_LAPSES);
			if (studyEnabled) {
				entity.setNextReviewAt(now);
			}

			Set<CollectionEntity> itemCollections = resolveRowCollections(
					user,
					baseCollections,
					userCollectionsByName,
					createdCollections,
					row.values.get(VaultImportField.COLLECTIONS)
			);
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
		List<VaultImportField> templateFields = VaultImportField.templateFields();
		try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			Sheet sheet = workbook.createSheet(TEMPLATE_SHEET_NAME);

			CellStyle headerStyle = workbook.createCellStyle();
			Font headerFont = workbook.createFont();
			headerFont.setBold(true);
			headerStyle.setFont(headerFont);

			Row headerRow = sheet.createRow(0);
			for (int i = 0; i < templateFields.size(); i++) {
				VaultImportField field = templateFields.get(i);
				Cell cell = headerRow.createCell(i);
				cell.setCellValue(field.getHeaderLabel());
				cell.setCellStyle(headerStyle);
				sheet.setColumnWidth(i, field.getColumnWidth() * 256);
			}

			List<Map<VaultImportField, String>> samples = List.of(
					Map.of(
							VaultImportField.SOURCE_TEXT, "check in",
							VaultImportField.TRANSLATED_TEXT, "registrarse (vuelo u hotel)",
							VaultImportField.SOURCE_LANGUAGE_CODE, LanguageDefaults.DEFAULT_SOURCE_LANGUAGE,
							VaultImportField.TARGET_LANGUAGE_CODE, LanguageDefaults.DEFAULT_TARGET_LANGUAGE,
							VaultImportField.ITEM_TYPE, LearningItemType.EXPRESSION.name(),
							VaultImportField.CONTEXT_SENTENCE, "You can check in online 24 hours before your flight.",
							VaultImportField.PERSONAL_NOTE, "Útil en aeropuertos",
							VaultImportField.COLLECTIONS, "Travel Essentials",
							VaultImportField.STUDY_ENABLED, Boolean.TRUE.toString()
					),
					Map.of(
							VaultImportField.SOURCE_TEXT, "resilient",
							VaultImportField.TRANSLATED_TEXT, "resiliente / resistente",
							VaultImportField.SOURCE_LANGUAGE_CODE, LanguageDefaults.DEFAULT_SOURCE_LANGUAGE,
							VaultImportField.TARGET_LANGUAGE_CODE, LanguageDefaults.DEFAULT_TARGET_LANGUAGE,
							VaultImportField.ITEM_TYPE, LearningItemType.WORD.name(),
							VaultImportField.CONTEXT_SENTENCE, "Our backend stayed resilient under heavy traffic.",
							VaultImportField.PERSONAL_NOTE, "Buena palabra para entrevistas",
							VaultImportField.COLLECTIONS, "Work, Interviews",
							VaultImportField.STUDY_ENABLED, Boolean.TRUE.toString()
					)
			);

			for (int r = 0; r < samples.size(); r++) {
				Row row = sheet.createRow(r + 1);
				Map<VaultImportField, String> sample = samples.get(r);
				for (int c = 0; c < templateFields.size(); c++) {
					row.createCell(c).setCellValue(sample.getOrDefault(templateFields.get(c), ""));
				}
			}

			workbook.write(out);
			return out.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException("Failed to generate Excel template", e);
		}
	}

	private void validateFile(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Please upload a non-empty Excel (.xlsx or .xls) file");
		}
		if (file.getSize() > MAX_FILE_SIZE_BYTES) {
			throw new IllegalArgumentException("File exceeds maximum allowed size of 5 MB");
		}
		String filename = file.getOriginalFilename() != null
				? file.getOriginalFilename().trim().toLowerCase(Locale.ROOT)
				: "";
		boolean supported = ALLOWED_EXTENSIONS.stream().anyMatch(filename::endsWith);
		if (!supported) {
			throw new IllegalArgumentException("Unsupported file format. Please upload an Excel file (.xlsx or .xls)");
		}
	}

	private Set<String> loadExistingDedupKeys(Long userId, boolean skipDuplicates) {
		Set<String> keys = new HashSet<>();
		if (!skipDuplicates) {
			return keys;
		}
		for (Object[] keyParts : itemRepository.findExistingKeysByUserId(userId)) {
			if (keyParts != null && keyParts.length >= 3
					&& keyParts[0] != null && keyParts[1] != null && keyParts[2] != null) {
				keys.add(buildDedupKey(keyParts[0].toString(), keyParts[1].toString(), keyParts[2].toString()));
			}
		}
		return keys;
	}

	private Set<CollectionEntity> resolveRowCollections(
			UserEntity user,
			Set<CollectionEntity> baseCollections,
			Map<String, CollectionEntity> userCollectionsByName,
			List<String> createdCollections,
			String rawCollectionsValue) {
		Set<CollectionEntity> itemCollections = new HashSet<>(baseCollections);
		String rawCollections = trimToNull(rawCollectionsValue);
		if (rawCollections == null) {
			return itemCollections;
		}
		for (String rawName : rawCollections.split("[,;]")) {
			String cleanName = trimToNull(rawName);
			if (cleanName == null) {
				continue;
			}
			if (cleanName.length() > SrsDefaults.MAX_COLLECTION_NAME_LENGTH) {
				cleanName = cleanName.substring(0, SrsDefaults.MAX_COLLECTION_NAME_LENGTH).trim();
			}
			String nameKey = cleanName.toLowerCase(Locale.ROOT);
			CollectionEntity col = userCollectionsByName.get(nameKey);
			if (col == null) {
				col = new CollectionEntity();
				col.setUser(user);
				col.setName(cleanName);
				int colorIdx = userCollectionsByName.size() % SrsDefaults.DEFAULT_COLLECTION_COLORS.size();
				col.setColor(SrsDefaults.DEFAULT_COLLECTION_COLORS.get(colorIdx));
				col = collectionRepository.save(col);
				userCollectionsByName.put(nameKey, col);
				createdCollections.add(col.getName());
			}
			itemCollections.add(col);
		}
		return itemCollections;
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
			Map<Integer, VaultImportField> columnMapping = new HashMap<>();
			for (Cell cell : headerRow) {
				String rawHeader = formatter.formatCellValue(cell);
				VaultImportField.fromRawName(rawHeader)
						.ifPresent(field -> columnMapping.put(cell.getColumnIndex(), field));
			}

			if (!columnMapping.containsValue(VaultImportField.SOURCE_TEXT)
					|| !columnMapping.containsValue(VaultImportField.TRANSLATED_TEXT)) {
				throw new IllegalArgumentException(
						"Excel header must include at least 'Palabra' (or 'sourceText') and 'Traducción' (or 'translatedText')");
			}

			while (rowIterator.hasNext()) {
				Row row = rowIterator.next();
				EnumMap<VaultImportField, String> values = new EnumMap<>(VaultImportField.class);
				boolean hasAnyValue = false;

				for (Map.Entry<Integer, VaultImportField> entry : columnMapping.entrySet()) {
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
		if (TRUTHY_VALUES.contains(lower)) {
			return true;
		}
		if (FALSY_VALUES.contains(lower)) {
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

	private record ParsedRow(int rowNumber, EnumMap<VaultImportField, String> values) {}
}
