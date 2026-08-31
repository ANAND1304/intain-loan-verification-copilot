package com.intain.loanverify.repository;

import com.intain.loanverify.entity.ValidationRuleConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ValidationRuleConfigRepository extends JpaRepository<ValidationRuleConfig, Long> {
    List<ValidationRuleConfig> findAllByEnabledTrue();
    Optional<ValidationRuleConfig> findByRuleCode(String ruleCode);
}
