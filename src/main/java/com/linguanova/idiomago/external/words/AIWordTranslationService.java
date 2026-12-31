package com.linguanova.idiomago.external.words;

import com.linguanova.idiomago.external.images.UnsplashService;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordTranslationEntity;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.wordTranslation.SaveMultipleWordTranslationDTO;
import com.linguanova.idiomago.presentation.dto.wordTranslation.SaveSingleWordTranslationDTO;
import com.linguanova.idiomago.service.impl.vocabulary.WordTranslationService;
import com.linguanova.idiomago.util.enums.Visibility;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AIWordTranslationService {

    private final OpenAIService openAIService;
    private final UnsplashService unsplashService;
    private final IUserRepository userRepository;
    private final WordTranslationService wordTranslationService;

    public AIWordTranslationService(
            OpenAIService openAIService,
            UnsplashService unsplashService,
            IUserRepository userRepository,
            WordTranslationService wordTranslationService) {
        this.openAIService = openAIService;
        this.unsplashService = unsplashService;
        this.userRepository = userRepository;
        this.wordTranslationService = wordTranslationService;
    }

    public UserEntity getOrThrowUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    public WordTranslationEntity saveMultipleWordsIA(SaveMultipleWordTranslationDTO dto) {
        UserEntity user = getOrThrowUser(dto.getUserId());
        IAResponse response = openAIService.getWordExplanation(dto.getWord(), dto.getLanguageCode());
        String imageUrl = unsplashService.getImageUrlForWord(dto.getWord());

        return wordTranslationService.saveTranslationFull(
                user, dto.getWord(), response.getWord(), response.getExample(), response.getDescription(),
                dto.getLanguageCode(), dto.getCategoryId(), imageUrl, Visibility.PUBLIC);
    }

    public WordTranslationEntity saveSingleWords(SaveSingleWordTranslationDTO dto) {
        UserEntity user = getOrThrowUser(dto.getUser());
        String imageUrl = unsplashService.getImageUrlForWord(dto.getWord());
        Visibility visibility = dto.getVisibility() != null ? dto.getVisibility() : Visibility.PUBLIC;

        return wordTranslationService.saveTranslationFull(
                user, dto.getWord(), dto.getWord(), dto.getExample(), dto.getDescription(),
                dto.getLanguageCode(), dto.getCategoryId(), imageUrl, visibility
        );
    }
}
