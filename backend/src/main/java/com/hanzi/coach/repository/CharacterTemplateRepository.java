package com.hanzi.coach.repository;

import com.hanzi.coach.model.CharacterTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CharacterTemplateRepository extends JpaRepository<CharacterTemplate, Long> {
    
    Optional<CharacterTemplate> findByCharacter(String character);
    
    boolean existsByCharacter(String character);
}
