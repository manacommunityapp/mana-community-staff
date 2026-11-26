package com.manacommunity.staff.repository;

import com.manacommunity.staff.entity.StaffAccessRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StaffAccessRuleRepository extends JpaRepository<StaffAccessRule, Long> {
    List<StaffAccessRule> findByStaffIdAndIsActiveTrueOrderByDayOfWeek(Long staffId);
    Optional<StaffAccessRule> findByStaffIdAndDayOfWeek(Long staffId, String dayOfWeek);
}
