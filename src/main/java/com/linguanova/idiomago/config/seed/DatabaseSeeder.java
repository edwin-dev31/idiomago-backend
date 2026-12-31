package com.linguanova.idiomago.config.seed;

import com.linguanova.idiomago.persistence.entity.vocabulary.CategoryEntity;
import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.engagement.FavoriteEntity;
import com.linguanova.idiomago.persistence.entity.engagement.FavoriteId;
import com.linguanova.idiomago.persistence.entity.vocabulary.LanguageEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.engagement.ReactionEntity;
import com.linguanova.idiomago.persistence.entity.vault.ReviewLogEntity;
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
import com.linguanova.idiomago.util.enums.ExerciseMode;
import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.enums.ReviewRating;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Idempotent open-source database seeder.
 * Run on demand with:
 *   ./mvnw spring-boot:run -Dspring-boot.run.arguments="--app.seed.only=true"
 * Or enable on startup with APP_SEED_ENABLED=true.
 */
@Component
public class DatabaseSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private static final Map<String, String> DEFAULT_LANGUAGES = new LinkedHashMap<>();
    static {
        DEFAULT_LANGUAGES.put("es", "spanish");
        DEFAULT_LANGUAGES.put("en", "english");
        DEFAULT_LANGUAGES.put("fr", "french");
        DEFAULT_LANGUAGES.put("de", "german");
        DEFAULT_LANGUAGES.put("pt", "portuguese");
        DEFAULT_LANGUAGES.put("it", "italian");
        DEFAULT_LANGUAGES.put("ja", "japanese");
        DEFAULT_LANGUAGES.put("ko", "korean");
        DEFAULT_LANGUAGES.put("zh", "chinese");
        DEFAULT_LANGUAGES.put("ru", "russian");
        DEFAULT_LANGUAGES.put("nl", "dutch");
        DEFAULT_LANGUAGES.put("ar", "arabic");
    }

    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "Nature",
            "Technology",
            "Education",
            "Animals",
            "Home",
            "Travel",
            "Food & Dining",
            "Work",
            "Daily Life",
            "Emotions"
    );

    private static final List<String> SAMPLE_EMOJIS = List.of("👍", "❤️", "🔥", "💯");

    private final ILanguageRepository languageRepository;
    private final ICategoryRepository categoryRepository;
    private final IUserRepository userRepository;
    private final IWordTransalationRepository wordTranslationRepository;
    private final ReactionRepository reactionRepository;
    private final IFavoriteRepository favoriteRepository;
    private final ICollectionRepository collectionRepository;
    private final ILearningItemRepository learningItemRepository;
    private final IReviewLogRepository reviewLogRepository;
    private final ILearningSituationRepository situationRepository;
    private final ILearningExpressionRepository expressionRepository;
    private final PasswordEncoder passwordEncoder;
    private final ConfigurableApplicationContext context;

    private final boolean seedEnabled;
    private final boolean seedOnly;
    private final String demoEmail;
    private final String demoPassword;

    public DatabaseSeeder(
            ILanguageRepository languageRepository,
            ICategoryRepository categoryRepository,
            IUserRepository userRepository,
            IWordTransalationRepository wordTranslationRepository,
            ReactionRepository reactionRepository,
            IFavoriteRepository favoriteRepository,
            ICollectionRepository collectionRepository,
            ILearningItemRepository learningItemRepository,
            IReviewLogRepository reviewLogRepository,
            ILearningSituationRepository situationRepository,
            ILearningExpressionRepository expressionRepository,
            PasswordEncoder passwordEncoder,
            ConfigurableApplicationContext context,
            @Value("${app.seed.enabled:false}") boolean seedEnabled,
            @Value("${app.seed.only:false}") boolean seedOnly,
            @Value("${app.seed.demo-email:demo@idiomago.local}") String demoEmail,
            @Value("${app.seed.demo-password:Demo1234!}") String demoPassword) {
        this.languageRepository = languageRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.wordTranslationRepository = wordTranslationRepository;
        this.reactionRepository = reactionRepository;
        this.favoriteRepository = favoriteRepository;
        this.collectionRepository = collectionRepository;
        this.learningItemRepository = learningItemRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.situationRepository = situationRepository;
        this.expressionRepository = expressionRepository;
        this.passwordEncoder = passwordEncoder;
        this.context = context;
        this.seedEnabled = seedEnabled;
        this.seedOnly = seedOnly;
        this.demoEmail = demoEmail;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedEnabled && !seedOnly) {
            return;
        }

        seedAll();

        if (seedOnly) {
            log.info("Seed-only mode completed. Shutting down cleanly.");
            int exitCode = SpringApplication.exit(context, () -> 0);
            System.exit(exitCode);
        }
    }

    @Transactional
    public void seedAll() {
        int addedLanguages = seedLanguages();
        int addedCategories = seedCategories();
        UserEntity demoUser = seedDemoUser();
        List<LearningItemEntity> createdVaultItems = seedDemoVault(demoUser);
        int addedReviewLogs = seedDemoReviewLogs(demoUser, createdVaultItems);
        int addedReactions = seedDemoReactions(demoUser);
        int addedFavorites = seedDemoFavorites(demoUser);

        log.info(
                "Idiomago seed complete -> Languages: {} (+{}), Categories: {} (+{}), Situations: {}, Expressions: {}, "
                        + "Demo Vault Items: +{}, Review Logs: +{}, Reactions: +{}, Favorites: +{} (demo login: {} / {})",
                languageRepository.count(),
                addedLanguages,
                categoryRepository.count(),
                addedCategories,
                situationRepository.count(),
                expressionRepository.count(),
                createdVaultItems.size(),
                addedReviewLogs,
                addedReactions,
                addedFavorites,
                demoEmail,
                demoPassword
        );
    }

    private int seedLanguages() {
        int added = 0;
        for (Map.Entry<String, String> entry : DEFAULT_LANGUAGES.entrySet()) {
            if (languageRepository.findByCode(entry.getKey()) == null) {
                LanguageEntity lang = new LanguageEntity();
                lang.setCode(entry.getKey());
                lang.setName(entry.getValue());
                languageRepository.save(lang);
                added++;
            }
        }
        return added;
    }

    private int seedCategories() {
        int added = 0;
        for (String name : DEFAULT_CATEGORIES) {
            if (!Boolean.TRUE.equals(categoryRepository.existsByName(name))) {
                CategoryEntity category = new CategoryEntity();
                category.setName(name);
                categoryRepository.save(category);
                added++;
            }
        }
        return added;
    }

    private UserEntity seedDemoUser() {
        return userRepository.findByEmail(demoEmail).orElseGet(() -> {
            UserEntity demo = new UserEntity();
            demo.setUsername("demo");
            demo.setEmail(demoEmail);
            demo.setPassword(passwordEncoder.encode(demoPassword));
            demo.setVerified(true);
            return userRepository.save(demo);
        });
    }

    private List<LearningItemEntity> seedDemoVault(UserEntity demoUser) {
        List<CollectionEntity> existingCollections = collectionRepository.findByUserIdOrderByNameAsc(demoUser.getId());
        if (!existingCollections.isEmpty()) {
            return List.of();
        }

        CollectionEntity travelCol = new CollectionEntity();
        travelCol.setUser(demoUser);
        travelCol.setName("Travel Essentials");
        travelCol.setDescription("Key phrases and vocabulary for airports and trips");
        travelCol.setColor("#2563EB");
        travelCol.setIcon("plane");
        travelCol = collectionRepository.save(travelCol);

        CollectionEntity idiomsCol = new CollectionEntity();
        idiomsCol.setUser(demoUser);
        idiomsCol.setName("Everyday Idioms");
        idiomsCol.setDescription("Natural idioms and phrasal verbs used daily");
        idiomsCol.setColor("#F59E0B");
        idiomsCol.setIcon("sparkles");
        idiomsCol = collectionRepository.save(idiomsCol);

        List<LearningItemEntity> starterItems = List.of(
                buildItem(demoUser, LearningItemType.EXPRESSION, "check in", "registrarse (vuelo u hotel)",
                        "You can check in online 24 hours before your flight.", travelCol),
                buildItem(demoUser, LearningItemType.EXPRESSION, "hit the road", "ponerse en camino / arrancar",
                        "Everything is packed—let's hit the road!", travelCol),
                buildItem(demoUser, LearningItemType.WORD, "boarding pass", "pase de abordar",
                        "Have your passport and boarding pass ready at the gate.", travelCol),
                buildItem(demoUser, LearningItemType.EXPRESSION, "figure out", "descifrar / resolver",
                        "We need to figure out why the deploy failed.", idiomsCol),
                buildItem(demoUser, LearningItemType.EXPRESSION, "break a leg", "¡mucha suerte!",
                        "You're going to crush your interview—break a leg!", idiomsCol),
                buildItem(demoUser, LearningItemType.WORD, "actually", "en realidad / de hecho",
                        "I actually started working here three years ago.", idiomsCol)
        );

        return learningItemRepository.saveAll(starterItems);
    }

    private int seedDemoReviewLogs(UserEntity demoUser, List<LearningItemEntity> createdItems) {
        if (createdItems.isEmpty() || !reviewLogRepository.findByUserIdOrderByReviewedAtDesc(demoUser.getId()).isEmpty()) {
            return 0;
        }

        LocalDateTime now = LocalDateTime.now();
        List<ReviewLogEntity> logs = new ArrayList<>();
        int count = Math.min(3, createdItems.size());
        for (int i = 0; i < count; i++) {
            ReviewLogEntity logEntry = new ReviewLogEntity();
            logEntry.setUser(demoUser);
            logEntry.setLearningItem(createdItems.get(i));
            logEntry.setExerciseMode(i == 0 ? ExerciseMode.FLASHCARD : (i == 1 ? ExerciseMode.CLOZE : ExerciseMode.LISTENING));
            logEntry.setRating(i == 2 ? ReviewRating.EASY : ReviewRating.GOOD);
            logEntry.setPreviousIntervalDays(0);
            logEntry.setNewIntervalDays(i == 2 ? 4 : 1);
            logEntry.setPreviousStatus(MasteryStatus.NEW);
            logEntry.setNewStatus(MasteryStatus.LEARNING);
            logEntry.setReviewedAt(i == 0 ? now.minusDays(1) : now.minusHours(2 - i));
            logs.add(logEntry);
        }

        reviewLogRepository.saveAll(logs);
        return logs.size();
    }

    private int seedDemoReactions(UserEntity demoUser) {
        if (reactionRepository.count() > 0) {
            return 0;
        }

        List<WordTranslationEntity> sampleTranslations =
                wordTranslationRepository.findAll(PageRequest.of(0, SAMPLE_EMOJIS.size())).getContent();
        if (sampleTranslations.isEmpty()) {
            return 0;
        }

        List<ReactionEntity> reactions = new ArrayList<>();
        for (int i = 0; i < sampleTranslations.size(); i++) {
            ReactionEntity reaction = new ReactionEntity();
            reaction.setUser(demoUser);
            reaction.setWordTranslation(sampleTranslations.get(i));
            reaction.setEmoji(SAMPLE_EMOJIS.get(i % SAMPLE_EMOJIS.size()));
            reactions.add(reaction);
        }

        reactionRepository.saveAll(reactions);
        return reactions.size();
    }

    private int seedDemoFavorites(UserEntity demoUser) {
        if (!favoriteRepository.findAllByUserId(demoUser.getId()).isEmpty()) {
            return 0;
        }

        List<WordTranslationEntity> sampleTranslations =
                wordTranslationRepository.findAll(PageRequest.of(0, 3)).getContent();
        if (sampleTranslations.isEmpty()) {
            return 0;
        }

        List<FavoriteEntity> favorites = new ArrayList<>();
        for (WordTranslationEntity wt : sampleTranslations) {
            FavoriteEntity fav = new FavoriteEntity();
            fav.setId(new FavoriteId(demoUser.getId(), wt.getId()));
            fav.setUser(demoUser);
            fav.setWordTranslation(wt);
            favorites.add(fav);
        }

        favoriteRepository.saveAll(favorites);
        return favorites.size();
    }

    private LearningItemEntity buildItem(
            UserEntity user,
            LearningItemType type,
            String sourceText,
            String translatedText,
            String contextSentence,
            CollectionEntity collection) {
        LearningItemEntity item = new LearningItemEntity();
        item.setUser(user);
        item.setItemType(type);
        item.setSourceLanguageCode("en");
        item.setTargetLanguageCode("es");
        item.setSourceText(sourceText);
        item.setTranslatedText(translatedText);
        item.setContextSentence(contextSentence);
        item.setStudyEnabled(true);
        item.setMasteryStatus(MasteryStatus.NEW);
        item.setNextReviewAt(LocalDateTime.now());
        item.setCollections(Set.of(collection));
        return item;
    }
}
