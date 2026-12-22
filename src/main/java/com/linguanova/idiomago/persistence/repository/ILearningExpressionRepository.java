package com.linguanova.idiomago.persistence.repository;

import com.linguanova.idiomago.persistence.entity.LearningExpressionEntity;
import com.linguanova.idiomago.util.ExpressionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ILearningExpressionRepository extends JpaRepository<LearningExpressionEntity, Long> {

    boolean existsByLanguageCodeIgnoreCaseAndExpressionIgnoreCaseAndType(
            String languageCode, String expression, ExpressionType type);

    @Query("""
            SELECT e FROM LearningExpressionEntity e
            WHERE (:situationSlug IS NULL OR LOWER(e.situation.slug) = LOWER(:situationSlug))
              AND (:type IS NULL OR e.type = :type)
              AND (:baseVerb IS NULL OR LOWER(e.baseVerb) = LOWER(:baseVerb))
              AND (:languageCode IS NULL OR LOWER(e.languageCode) = LOWER(:languageCode))
              AND (:search IS NULL OR LOWER(e.expression) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.meaningEs) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.exampleSentence) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY e.situation.sortOrder ASC, e.type ASC, e.expression ASC
            """)
    Page<LearningExpressionEntity> search(
            @Param("situationSlug") String situationSlug,
            @Param("type") ExpressionType type,
            @Param("baseVerb") String baseVerb,
            @Param("languageCode") String languageCode,
            @Param("search") String search,
            Pageable pageable);

    @Query("""
            SELECT DISTINCT LOWER(e.baseVerb) FROM LearningExpressionEntity e
            WHERE e.baseVerb IS NOT NULL AND e.baseVerb <> ''
            ORDER BY LOWER(e.baseVerb) ASC
            """)
    List<String> findDistinctBaseVerbs();

    @Query("""
            SELECT e.situation.id, e.type, COUNT(e)
            FROM LearningExpressionEntity e
            GROUP BY e.situation.id, e.type
            """)
    List<Object[]> countGroupedBySituationAndType();
}
