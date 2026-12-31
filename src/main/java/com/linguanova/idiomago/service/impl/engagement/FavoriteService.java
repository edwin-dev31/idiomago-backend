package com.linguanova.idiomago.service.impl.engagement;

import com.linguanova.idiomago.persistence.entity.engagement.FavoriteEntity;
import com.linguanova.idiomago.persistence.entity.engagement.FavoriteId;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordTranslationEntity;
import com.linguanova.idiomago.persistence.repository.engagement.IFavoriteRepository;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordTransalationRepository;
import com.linguanova.idiomago.presentation.dto.favorite.CreateFavoriteDTO;
import com.linguanova.idiomago.presentation.dto.favorite.FavoriteDTO;
import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import com.linguanova.idiomago.util.mapper.interfaces.favorite.IFavoriteMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FavoriteService {

	private final IFavoriteRepository repository;
	private final IUserRepository userRepository;
	private final IWordTransalationRepository wordTranslationRepository;
	private final IFavoriteMapper mapper;
	private final ILearningItemRepository learningItemRepository;

	@Autowired
	public FavoriteService(
		IFavoriteRepository repository,
		IUserRepository userRepository,
		IWordTransalationRepository wordTranslationRepository,
		IFavoriteMapper mapper,
		ILearningItemRepository learningItemRepository
	) {
		this.repository = repository;
		this.userRepository = userRepository;
		this.wordTranslationRepository = wordTranslationRepository;
		this.mapper = mapper;
		this.learningItemRepository = learningItemRepository;
	}

	@Transactional
	public FavoriteDTO save(CreateFavoriteDTO dto) {
		UserEntity user = userRepository.findById(dto.getUserId())
			.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		WordTranslationEntity wordTranslation = wordTranslationRepository.findById(dto.getWordTranslationId())
			.orElseThrow(() -> new ResourceNotFoundException("Word translation not found"));

		FavoriteEntity entity = mapper.mapFrom(dto, user, wordTranslation);
		FavoriteId favoriteId = new FavoriteId(dto.getUserId(), dto.getWordTranslationId());
		entity.setId(favoriteId);

		FavoriteDTO saved = mapper.mapTo(repository.save(entity));
		syncFavoriteToVault(user, wordTranslation);
		return saved;
	}

	private void syncFavoriteToVault(UserEntity user, WordTranslationEntity wordTranslation) {
		if (learningItemRepository == null || wordTranslation.getWord() == null) {
			return;
		}
		String sourceText = wordTranslation.getWord().getName();
		String translatedText = wordTranslation.getTranslatedWord();
		if (sourceText == null || sourceText.isBlank() || translatedText == null || translatedText.isBlank()) {
			return;
		}
		String cleanSource = sourceText.trim();
		if (learningItemRepository.existsByUserIdAndSourceTextIgnoreCase(user.getId(), cleanSource)) {
			return;
		}

		String sourceLang = (wordTranslation.getLanguage() != null
				&& wordTranslation.getLanguage().getCode() != null
				&& !wordTranslation.getLanguage().getCode().isBlank())
			? wordTranslation.getLanguage().getCode().trim().toLowerCase()
			: "en";
		String targetLang = "es".equalsIgnoreCase(sourceLang) ? "en" : "es";

		LearningItemEntity item = new LearningItemEntity();
		item.setUser(user);
		item.setItemType(cleanSource.contains(" ") ? LearningItemType.EXPRESSION : LearningItemType.WORD);
		item.setSourceLanguageCode(sourceLang);
		item.setTargetLanguageCode(targetLang);
		item.setSourceText(cleanSource);
		item.setTranslatedText(translatedText.trim());
		item.setContextSentence(wordTranslation.getTranslatedExample());
		item.setPersonalNote(wordTranslation.getTranslatedDescription());
		item.setAudioUrl(wordTranslation.getAudioUrl());
		item.setStudyEnabled(true);

		learningItemRepository.save(item);
	}

	public void delete(Long userId, Long wordTranslationId) {
		FavoriteId id = new FavoriteId(userId, wordTranslationId);
		if (!repository.existsById(id)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Favorite not found");
		}
		repository.deleteById(id);
	}

	public List<FavoriteDTO> getAll() {
		return repository.findAll().stream().map(mapper::mapTo).toList();
	}

	public List<FavoriteDTO> getByUserId(Long userId) {
		userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		return repository.findAllByUserId(userId).stream().map(mapper::mapTo).toList();
	}
}
