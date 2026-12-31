package com.linguanova.idiomago.config.seed;

import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.engagement.FavoriteEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.LanguageEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordTranslationEntity;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.vault.ICollectionRepository;
import com.linguanova.idiomago.persistence.repository.vault.IReviewLogRepository;
import com.linguanova.idiomago.persistence.repository.learning.ILearningSituationRepository;
import com.linguanova.idiomago.persistence.repository.learning.ILearningExpressionRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.ICategoryRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.ILanguageRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordTransalationRepository;
import com.linguanova.idiomago.persistence.repository.engagement.IFavoriteRepository;
import com.linguanova.idiomago.persistence.repository.engagement.ReactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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
    @Mock private IWordTransalationRepository wordTranslationRepository;
    @Mock private ReactionRepository reactionRepository;
    @Mock private IFavoriteRepository favoriteRepository;
    @Mock private ICollectionRepository collectionRepository;
    @Mock private ILearningItemRepository learningItemRepository;
    @Mock private IReviewLogRepository reviewLogRepository;
    @Mock private ILearningSituationRepository situationRepository;
    @Mock private ILearningExpressionRepository expressionRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ConfigurableApplicationContext context;

    private DatabaseSeeder buildSeeder(boolean enabled, boolean seedOnly) {
        return new DatabaseSeeder(
                languageRepository, categoryRepository, userRepository,
                wordTranslationRepository, reactionRepository, favoriteRepository,
                collectionRepository, learningItemRepository, reviewLogRepository,
                situationRepository, expressionRepository,
                passwordEncoder, context, enabled, seedOnly, "demo@idiomago.local", "Demo1234!"
        );
    }

    @Test
    void run_doesNothingWhenDisabled() {
        DatabaseSeeder seeder = buildSeeder(false, false);

        seeder.run(new DefaultApplicationArguments());

        verifyNoInteractions(languageRepository, categoryRepository, userRepository, reactionRepository, favoriteRepository);
    }

    @Test
    void seedAll_createsAllStarterEntitiesIncludingReactionsFavoritesAndReviewLogs() {
        DatabaseSeeder seeder = buildSeeder(true, false);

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
        when(learningItemRepository.saveAll(any())).thenAnswer(inv -> {
            List<LearningItemEntity> items = inv.getArgument(0);
            return items;
        });
        when(reviewLogRepository.findByUserIdOrderByReviewedAtDesc(77L)).thenReturn(List.of());
        when(reactionRepository.count()).thenReturn(0L);
        when(favoriteRepository.findAllByUserId(77L)).thenReturn(List.of());

        WordTranslationEntity wt1 = new WordTranslationEntity();
        wt1.setId(1L);
        WordTranslationEntity wt2 = new WordTranslationEntity();
        wt2.setId(2L);
        when(wordTranslationRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(wt1, wt2)));

        seeder.seedAll();

        verify(languageRepository, times(12)).save(any(LanguageEntity.class));
        verify(categoryRepository, times(10)).save(any());
        verify(userRepository, times(1)).save(any(UserEntity.class));
        verify(collectionRepository, times(2)).save(any(CollectionEntity.class));
        verify(learningItemRepository, times(1)).saveAll(any());
        verify(reviewLogRepository, times(1)).saveAll(any());
        verify(reactionRepository, times(1)).saveAll(any());
        verify(favoriteRepository, times(1)).saveAll(any());
    }

    @Test
    void seedAll_skipsAlreadySeededRecords() {
        DatabaseSeeder seeder = buildSeeder(true, false);

        UserEntity existingDemo = new UserEntity();
        existingDemo.setId(77L);
        existingDemo.setEmail("demo@idiomago.local");

        when(languageRepository.findByCode(anyString())).thenReturn(new LanguageEntity());
        when(categoryRepository.existsByName(anyString())).thenReturn(true);
        when(userRepository.findByEmail("demo@idiomago.local")).thenReturn(Optional.of(existingDemo));
        when(collectionRepository.findByUserIdOrderByNameAsc(77L)).thenReturn(List.of(new CollectionEntity()));
        when(reactionRepository.count()).thenReturn(4L);
        when(favoriteRepository.findAllByUserId(77L)).thenReturn(List.of(new FavoriteEntity()));

        seeder.seedAll();

        verify(languageRepository, never()).save(any());
        verify(categoryRepository, never()).save(any());
        verify(userRepository, never()).save(any());
        verify(learningItemRepository, never()).saveAll(any());
        verify(reviewLogRepository, never()).saveAll(any());
        verify(reactionRepository, never()).saveAll(any());
        verify(favoriteRepository, never()).saveAll(any());
    }
}
