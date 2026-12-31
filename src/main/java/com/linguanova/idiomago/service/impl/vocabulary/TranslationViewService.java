package com.linguanova.idiomago.service.impl.vocabulary;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.external.images.UnsplashService;
import com.linguanova.idiomago.external.words.AIWordTranslationService;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordTranslationEntity;
import com.linguanova.idiomago.persistence.repository.vocabulary.ITranslationView;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordTransalationRepository;
import com.linguanova.idiomago.persistence.view.TranslationView;
import com.linguanova.idiomago.presentation.dto.wordTranslation.SaveMultipleWordTranslationDTO;
import com.linguanova.idiomago.presentation.dto.wordTranslation.SaveSingleWordTranslationDTO;
import com.linguanova.idiomago.service.interfaces.ITranslationViewService;
import com.linguanova.idiomago.util.enums.Visibility;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class TranslationViewService implements ITranslationViewService {

	private final ITranslationView repository;
	private final IWordTransalationRepository wordTranslationRepository;
	private final AIWordTranslationService aiWordTranslationService;
	private final UnsplashService unsplashService;
	private final AuthenticatedUserService authenticatedUserService;

	public TranslationViewService(
			ITranslationView translationViewRepository,
			IWordTransalationRepository wordTranslationRepository,
			AIWordTranslationService aiWordTranslationService,
			UnsplashService unsplashService,
			AuthenticatedUserService authenticatedUserService) {
		this.repository = translationViewRepository;
		this.wordTranslationRepository = wordTranslationRepository;
		this.aiWordTranslationService = aiWordTranslationService;
		this.unsplashService = unsplashService;
		this.authenticatedUserService = authenticatedUserService;
	}

	@Override
	public List<TranslationView> findAll() {
		return repository.findByVisibility(Visibility.PUBLIC);
	}

	@Override
	public List<TranslationView> findToFavorite() {
		return authenticatedUserService.getCurrentUserOptional()
				.map(user -> repository.findByVisibilityOrUserId(Visibility.PUBLIC, user.getId()))
				.orElseGet(() -> repository.findByVisibility(Visibility.PUBLIC));
	}

	@Override
	public List<TranslationView> saveMultipleWords(SaveMultipleWordTranslationDTO newMultipleTranslation) {
		List<TranslationView> results = searchAllViews(newMultipleTranslation.getWord(), newMultipleTranslation.getLanguageCode());
		if (!results.isEmpty()) {
			return results;
		}

		SaveMultipleWordTranslationDTO multiple = new SaveMultipleWordTranslationDTO(
				newMultipleTranslation.getUserId(),
				newMultipleTranslation.getWord(),
				newMultipleTranslation.getLanguageCode(),
				newMultipleTranslation.getCategoryId()
		);
		aiWordTranslationService.saveMultipleWordsIA(multiple);

		return searchAllViews(newMultipleTranslation.getWord(), newMultipleTranslation.getLanguageCode());
	}

	@Override
	public List<TranslationView> saveSingleWords(SaveSingleWordTranslationDTO newTranslation) {
		aiWordTranslationService.saveSingleWords(newTranslation);
		return searchAllViews(newTranslation.getWord(), newTranslation.getLanguageCode());
	}

	@Override
	public List<TranslationView> searchAllViews(String query, String languageCode) {
		Long currentUserId = authenticatedUserService.getCurrentUserOptional()
				.map(u -> u.getId())
				.orElse(null);

		List<TranslationView> matches = repository.findByTranslatedWordIgnoreCaseOrderByLanguageCode(query);

		if (matches.isEmpty()) {
			matches = repository.findByOriginalWordIgnoreCaseOrderByLanguageCode(query);
		}

		if (matches.isEmpty()) {
			return List.of();
		}

		Long wordId = matches.get(0).getWordId();
		return repository.findByWordIdAndLanguageCode(wordId, languageCode).stream()
				.filter(tv -> tv.getVisibility() == Visibility.PUBLIC
						|| (currentUserId != null && currentUserId.equals(tv.getUserId())))
				.toList();
	}

	@Override
	public List<TranslationView> getAllByWord(String word) {
		return repository.findByTranslatedWordIgnoreCaseAndVisibilityOrderByLanguageCode(word, Visibility.PUBLIC);
	}

	@Override
	public List<TranslationView> getAllByLanguage(String languageCode) {
		return repository.findByLanguageCodeAndVisibilityOrderByOriginalWord(languageCode, Visibility.PUBLIC);
	}

	@Override
	public List<TranslationView> searchByLang(String lang) {
		return repository.findByLanguageCodeIgnoreCaseAndVisibility(lang, Visibility.PUBLIC);
	}

	@Override
	public List<TranslationView> searchByCategory(long categoryId) {
		return repository.findByCategoryIdAndVisibility(categoryId, Visibility.PUBLIC);
	}

	@Override
	public List<TranslationView> searchByDescription(String partial) {
		return repository.findByTranslatedDescriptionContainingIgnoreCaseAndVisibility(partial, Visibility.PUBLIC);
	}

	@Override
	public List<TranslationView> searchByPartialExample(String partial) {
		return repository.findByTranslatedExampleContainingIgnoreCaseAndVisibility(partial, Visibility.PUBLIC);
	}

	@Override
	public List<TranslationView> searchByPartialWord(String partial) {
		return repository.findByTranslatedWordContainingIgnoreCaseAndVisibility(partial, Visibility.PUBLIC);
	}

	private String searchImage(String word) {
		return unsplashService.getImageUrlForWord(word);
	}

	@Override
	public void importImages() {
		List<TranslationView> translations = repository.findAll();
		List<WordTranslationEntity> updatedList = new ArrayList<>();

		for (TranslationView item : translations) {
			if (item.getImageUrl() == null || item.getImageUrl().isBlank()) {
				Long wordTranslationId = item.getWordTranslationId();
				Optional<WordTranslationEntity> temWord = wordTranslationRepository.findById(wordTranslationId);

				temWord.ifPresent(wordTranslation -> {
					String word = wordTranslation.getWord().getName();
					String generatedUrl = searchImage(word);
					wordTranslation.setImageUrl(generatedUrl);
					updatedList.add(wordTranslation);
				});
			}
		}

		wordTranslationRepository.saveAll(updatedList);
	}

	@Override
	public String changeImages(Long wordTranslationId) {
		WordTranslationEntity wordTranslation = wordTranslationRepository.findById(wordTranslationId)
				.orElseThrow(() -> new ResourceNotFoundException("Translation not found with id: " + wordTranslationId));

		if (wordTranslation.getUser() != null) {
			authenticatedUserService.requireSameUser(wordTranslation.getUser().getId());
		}

		String word = wordTranslation.getWord().getName();
		String generatedUrl = searchImage(word);

		wordTranslation.setImageUrl(generatedUrl);
		wordTranslationRepository.save(wordTranslation);

		return generatedUrl;
	}

	@Override
	public List<TranslationView> findByUser(Long userId) {
		return repository.findByUserId(userId);
	}
}
