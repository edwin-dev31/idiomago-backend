package com.linguanova.idiomago.persistence.repository.vocabulary;

import com.linguanova.idiomago.persistence.view.TranslationView;
import com.linguanova.idiomago.util.enums.Visibility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ITranslationView extends JpaRepository<TranslationView, Long> {

	List<TranslationView> findByVisibility(Visibility visibility);
	List<TranslationView> findByVisibilityOrUserId(Visibility visibility, Long userId);
	List<TranslationView> findByUserId(Long userId);
	Optional<TranslationView> findByTranslatedWordAndLanguageCode(String word, String languageCode);

	List<TranslationView> findByWordIdAndLanguageCode(Long wordId, String languageCode);
	List<TranslationView> findByOriginalWordIgnoreCaseOrderByLanguageCode(String word);
	List<TranslationView> findByTranslatedWordIgnoreCaseAndVisibilityOrderByLanguageCode(String translatedWord, Visibility visibility);
	List<TranslationView> findByTranslatedWordIgnoreCaseOrderByLanguageCode(String translatedWord);

	List<TranslationView> findByLanguageCodeAndVisibilityOrderByOriginalWord(String languageCode, Visibility visibility);
	List<TranslationView> findByTranslatedWordContainingIgnoreCaseAndVisibility(String partialWord, Visibility visibility);
	List<TranslationView> findByLanguageCodeIgnoreCaseAndVisibility(String languageCode, Visibility visibility);
	List<TranslationView> findByCategoryIdAndVisibility(Long categoryId, Visibility visibility);
	List<TranslationView> findByTranslatedDescriptionContainingIgnoreCaseAndVisibility(String partial, Visibility visibility);
	List<TranslationView> findByTranslatedExampleContainingIgnoreCaseAndVisibility(String partial, Visibility visibility);
}
