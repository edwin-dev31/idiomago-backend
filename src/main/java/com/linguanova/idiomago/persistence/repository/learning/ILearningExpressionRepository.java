package com.linguanova.idiomago.persistence.repository.learning;

import com.linguanova.idiomago.persistence.entity.learning.LearningExpressionEntity;
import com.linguanova.idiomago.util.enums.ExpressionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ILearningExpressionRepository
        extends JpaRepository<LearningExpressionEntity, Long>, JpaSpecificationExecutor<LearningExpressionEntity> {

    boolean existsByLanguageCodeIgnoreCaseAndExpressionIgnoreCaseAndType(
            String languageCode, String expression, ExpressionType type);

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
