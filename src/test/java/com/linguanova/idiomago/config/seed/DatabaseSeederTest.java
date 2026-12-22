package com.linguanova.idiomago.config.seed;

import com.linguanova.idiomago.persistence.entity.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.LanguageEntity;
import com.linguanova.idiomago.persistence.entity.UserEntity;
import com.linguanova.idiomago.persistence.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatabaseSeederTest {

    @Mock private ILanguageRepository languageRepository;
    @Mock private ICategoryRepository categoryRepository;
    @Mock private IUserRepository userRepository;
    @Mock private ICollectionRepository collectionRepository;
    @Mock private ILearningItemRepository learningItemRepository;
    @Mock private ILearningSituationRepository situationRepository;
    @Mock private ILearningExpressionRepository expressionRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ConfigurableApplicationContext context;

    @Test
    void run_doesNothingWhenDisabled() {
        DatabaseSeeder seeder = new DatabaseSeeder(
                languageRepository, categoryRepository, userRepository, collectionRepository,
                learningItemRepository, situationRepository, expressionRepository,
                passwordEncoder, context, false, false, "demo@idiomago.local", "Demo1234!"
        );

        seeder.run(new DefaultApplicationArguments());

        verifyNoInteractions(languageRepository, categoryRepository, userRepository);
    }

    @Test
    void seedAll_createsMissingDataAndIsIdempotent() {
        DatabaseSeeder seeder = new DatabaseSeeder(
                languageRepository, categoryRepository, userRepository, collectionRepository,
                learningItemRepository, situationRepository, expressionRepository,
                passwordEncoder, context, true, false, "demo@idiomago.local", "Demo1234!"
        );

        when(languageRepository.findByCode(anyString())).thenReturn(null);
        when(categoryRepository.existsByName(anyString())).thenReturn(false);
        when(userRepository.findByEmail("demo@idiomago.local")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Demo1234!")).thenReturn("$2a$encoded");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> {
            UserEntity u = inv.getArgument(0);
            u.setId(77L);
            return u;
        });
        when(collectionRepository.findByUserIdOrderByNameAsc(77L)).thenReturn(List.of());
        when(collectionRepository.save(any(CollectionEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        seeder.seedAll();

        verify(languageRepository, times(12)).save(any(LanguageEntity.class));
        verify(categoryRepository, times(10)).save(any());
        verify(userRepository, times(1)).save(any(UserEntity.class));
        verify(collectionRepository, times(2)).save(any(CollectionEntity.class));
        verify(learningItemRepository, times(1)).saveAll(any());
    }

    @Test
    void seedAll_skipsAlreadySeededRecords() {
        DatabaseSeeder seeder = new DatabaseSeeder(
                languageRepository, categoryRepository, userRepository, collectionRepository,
                learningItemRepository, situationRepository, expressionRepository,
                passwordEncoder, context, true, false, "demo@idiomago.local", "Demo1234!"
        );

        UserEntity existingDemo = new UserEntity();
        existingDemo.setId(77L);
        existingDemo.setEmail("demo@idiomago.local");

        when(languageRepository.findByCode(anyString())).thenReturn(new LanguageEntity());
        when(categoryRepository.existsByName(anyString())).thenReturn(true);
        when(userRepository.findByEmail("demo@idiomago.local")).thenReturn(Optional.of(existingDemo));
        when(collectionRepository.findByUserIdOrderByNameAsc(77L)).thenReturn(List.of(new CollectionEntity()));

        seeder.seedAll();

        verify(languageRepository, never()).save(any());
        verify(categoryRepository, never()).save(any());
        verify(userRepository, never()).save(any());
        verify(learningItemRepository, never()).saveAll(any());
    }
}
