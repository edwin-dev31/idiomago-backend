package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.vault.ICollectionRepository;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.vault.BatchImportResultDTO;
import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VaultBatchImportServiceTest {

    @Mock
    private ILearningItemRepository itemRepository;
    @Mock
    private ICollectionRepository collectionRepository;
    @Mock
    private IUserRepository userRepository;

    private LearningItemService learningItemService;
    private VaultBatchImportService batchImportService;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        learningItemService = new LearningItemService(itemRepository, collectionRepository, userRepository);
        batchImportService = new VaultBatchImportService(
                itemRepository, collectionRepository, userRepository, learningItemService);

        user = new UserEntity();
        user.setId(1L);
        user.setUsername("tester");
        user.setEmail("tester@idiomago.local");
    }

    @Test
    void importFile_excel_importsValidRowsCreatesCollectionsAndSkipsDuplicatesAndErrors() throws Exception {
        byte[] xlsxBytes;
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Words");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Palabra");
            header.createCell(1).setCellValue("Traducción");
            header.createCell(2).setCellValue("Ejemplo");
            header.createCell(3).setCellValue("Grupos");

            // Row 2: valid expression (inferred) + new collection
            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("check in");
            r1.createCell(1).setCellValue("registrarse");
            r1.createCell(2).setCellValue("Check in online before the flight.");
            r1.createCell(3).setCellValue("Travel");

            // Row 3: duplicate of existing DB item
            Row r2 = sheet.createRow(2);
            r2.createCell(0).setCellValue("resilient");
            r2.createCell(1).setCellValue("resiliente");

            // Row 4: missing translation -> row error
            Row r3 = sheet.createRow(3);
            r3.createCell(0).setCellValue("orphan");

            // Row 5: valid phrase (4+ words inferred)
            Row r4 = sheet.createRow(4);
            r4.createCell(0).setCellValue("break a leg today");
            r4.createCell(1).setCellValue("mucha suerte hoy");

            wb.write(out);
            xlsxBytes = out.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "vocab.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                xlsxBytes
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(collectionRepository.findByUserIdOrderByNameAsc(1L)).thenReturn(List.of());
        when(itemRepository.findExistingKeysByUserId(1L))
                .thenReturn(List.<Object[]>of(new Object[]{"resilient", "en", "es"}));
        when(collectionRepository.save(any(CollectionEntity.class))).thenAnswer(inv -> {
            CollectionEntity col = inv.getArgument(0);
            col.setId(50L);
            return col;
        });
        when(itemRepository.saveAll(anyList())).thenAnswer(inv -> {
            List<LearningItemEntity> items = inv.getArgument(0);
            long id = 100L;
            for (LearningItemEntity item : items) {
                item.setId(id++);
            }
            return items;
        });

        BatchImportResultDTO result = batchImportService.importFile(
                1L, file, "en", "es", true, true, List.of());

        assertEquals(4, result.getTotalRows());
        assertEquals(2, result.getImportedCount());
        assertEquals(1, result.getSkippedDuplicatesCount());
        assertEquals(1, result.getErrorCount());
        assertEquals(List.of("Travel"), result.getCreatedCollections());
        assertEquals(4, result.getErrors().get(0).getRow());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<LearningItemEntity>> savedCaptor = ArgumentCaptor.forClass(List.class);
        verify(itemRepository).saveAll(savedCaptor.capture());
        List<LearningItemEntity> saved = savedCaptor.getValue();
        assertEquals(2, saved.size());

        LearningItemEntity first = saved.get(0);
        assertEquals(LearningItemType.EXPRESSION, first.getItemType());
        assertEquals(MasteryStatus.NEW, first.getMasteryStatus());
        assertEquals(2.5, first.getEaseFactor());
        assertTrue(first.getStudyEnabled());
        assertNotNull(first.getNextReviewAt());
        assertEquals(1, first.getCollections().size());

        LearningItemEntity second = saved.get(1);
        assertEquals(LearningItemType.PHRASE, second.getItemType());
    }

    @Test
    void importFile_excel_respectsExplicitColumnsAndStudyDisabled() throws Exception {
        byte[] xlsxBytes;
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Vault");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("sourceText");
            header.createCell(1).setCellValue("translatedText");
            header.createCell(2).setCellValue("sourceLanguageCode");
            header.createCell(3).setCellValue("targetLanguageCode");
            header.createCell(4).setCellValue("itemType");
            header.createCell(5).setCellValue("studyEnabled");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("figure out");
            r1.createCell(1).setCellValue("descifrar / resolver");
            r1.createCell(2).setCellValue("en");
            r1.createCell(3).setCellValue("es");
            r1.createCell(4).setCellValue("EXPRESSION");
            r1.createCell(5).setCellValue("false");

            Row r2 = sheet.createRow(2);
            r2.createCell(0).setCellValue("deadline");
            r2.createCell(1).setCellValue("fecha límite");
            r2.createCell(2).setCellValue("en");
            r2.createCell(3).setCellValue("es");
            r2.createCell(4).setCellValue("PALABRA");

            wb.write(out);
            xlsxBytes = out.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "vault.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                xlsxBytes
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(collectionRepository.findByUserIdOrderByNameAsc(1L)).thenReturn(List.of());
        when(itemRepository.findExistingKeysByUserId(1L)).thenReturn(List.of());
        when(itemRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        BatchImportResultDTO result = batchImportService.importFile(
                1L, file, "en", "es", true, true, null);

        assertEquals(2, result.getTotalRows());
        assertEquals(2, result.getImportedCount());
        assertEquals(0, result.getErrorCount());
        assertFalse(result.getItems().get(0).getStudyEnabled());
        assertNull(result.getItems().get(0).getNextReviewAt());
        assertEquals(LearningItemType.WORD, result.getItems().get(1).getItemType());
        assertTrue(result.getItems().get(1).getStudyEnabled());
    }

    @Test
    void importFile_rejectsNonExcelAndEmptyFiles() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.xlsx", "application/octet-stream", new byte[0]);
        assertThrows(IllegalArgumentException.class,
                () -> batchImportService.importFile(1L, empty, "en", "es", true, true, null));

        MockMultipartFile xml = new MockMultipartFile("file", "words.xml", "application/xml", "<items/>".getBytes());
        assertThrows(IllegalArgumentException.class,
                () -> batchImportService.importFile(1L, xml, "en", "es", true, true, null));
    }

    @Test
    void generateExcelTemplate_producesValidWorkbook() {
        byte[] xlsx = batchImportService.generateExcelTemplate();
        assertTrue(xlsx.length > 0);
    }
}
