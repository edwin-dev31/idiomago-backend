package com.linguanova.idiomago.config.seed;

import com.linguanova.idiomago.persistence.entity.CategoryEntity;
import com.linguanova.idiomago.persistence.entity.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.LanguageEntity;
import com.linguanova.idiomago.persistence.entity.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.UserEntity;
import com.linguanova.idiomago.persistence.repository.*;
import com.linguanova.idiomago.util.LearningItemType;
import com.linguanova.idiomago.util.MasteryStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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

    private final ILanguageRepository languageRepository;
    private final ICategoryRepository categoryRepository;
    private final IUserRepository userRepository;
    private final ICollectionRepository collectionRepository;
    private final ILearningItemRepository learningItemRepository;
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
            ICollectionRepository collectionRepository,
            ILearningItemRepository learningItemRepository,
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
        this.collectionRepository = collectionRepository;
        this.learningItemRepository = learningItemRepository;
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
        int addedVaultItems = seedDemoVault(demoUser);

        log.info(
                "Idiomago seed complete -> Languages: {} (+{}), Categories: {} (+{}), Situations: {}, Expressions: {}, Demo Vault Items Added: {} (demo login: {} / {})",
                languageRepository.count(),
                addedLanguages,
                categoryRepository.count(),
                addedCategories,
                situationRepository.count(),
                expressionRepository.count(),
                addedVaultItems,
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

    private int seedDemoVault(UserEntity demoUser) {
        List<CollectionEntity> existingCollections = collectionRepository.findByUserIdOrderByNameAsc(demoUser.getId());
        if (!existingCollections.isEmpty()) {
            return 0;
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

        learningItemRepository.saveAll(starterItems);
        return starterItems.size();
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
