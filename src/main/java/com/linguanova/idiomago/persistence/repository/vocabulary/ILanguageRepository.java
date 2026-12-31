package com.linguanova.idiomago.persistence.repository.vocabulary;

import com.linguanova.idiomago.persistence.entity.vocabulary.LanguageEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ILanguageRepository extends JpaRepository<LanguageEntity, Long> {
    LanguageEntity findByCode(String code);

}
