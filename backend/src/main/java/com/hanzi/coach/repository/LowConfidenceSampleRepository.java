package com.hanzi.coach.repository;

import com.hanzi.coach.model.LowConfidenceSample;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LowConfidenceSampleRepository extends JpaRepository<LowConfidenceSample, Long> {
    
    List<LowConfidenceSample> findByStatusOrderByConfidenceAsc(LowConfidenceSample.SampleStatus status);
    
    List<LowConfidenceSample> findByStatusAndCharacter(LowConfidenceSample.SampleStatus status, String character);
    
    List<LowConfidenceSample> findByStatusAndUsedForTrainingFalse(LowConfidenceSample.SampleStatus status);
    
    @Query("SELECT s FROM LowConfidenceSample s WHERE s.status = 'REVIEWED' AND s.usedForTraining = false ORDER BY s.submittedAt ASC")
    List<LowConfidenceSample> findReadyForTraining();
    
    long countByStatus(LowConfidenceSample.SampleStatus status);
    
    List<LowConfidenceSample> findByCharacterOrderBySubmittedAtDesc(String character);
}
