package com.manacommunity.staff.repository;

import com.manacommunity.staff.entity.StaffLeave;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface StaffLeaveRepository extends JpaRepository<StaffLeave, Long> {
    @Query("SELECT l FROM StaffLeave l WHERE l.staffId = :staffId AND FUNCTION('TO_CHAR', l.leaveDate, 'YYYY-MM') = :month ORDER BY l.leaveDate")
    List<StaffLeave> findByStaffIdAndMonth(@Param("staffId") Long staffId, @Param("month") String month);

    List<StaffLeave> findByStaffIdAndCommunityIdAndLeaveDateBetweenOrderByLeaveDate(
            Long staffId, Long communityId, LocalDate from, LocalDate to);

    Optional<StaffLeave> findByStaffIdAndLeaveDate(Long staffId, LocalDate leaveDate);
}
