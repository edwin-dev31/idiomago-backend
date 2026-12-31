package com.linguanova.idiomago.persistence.repository.vocabulary;

import com.linguanova.idiomago.persistence.entity.vocabulary.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ICategoryRepository extends JpaRepository<CategoryEntity, Long> {
    Boolean existsByName(String name);
}
