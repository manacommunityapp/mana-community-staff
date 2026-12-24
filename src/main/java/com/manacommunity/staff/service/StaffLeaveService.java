package com.manacommunity.staff.service;

import com.manacommunity.common.exception.ResourceNotFoundException;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.staff.entity.StaffLeave;
import com.manacommunity.staff.repository.StaffLeaveRepository;
import com.manacommunity.staff.security.StaffAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StaffLeaveService {

    private static final String APPROVED = "APPROVED", CANCELLED = "CANCELLED";

    private final StaffLeaveRepository repo;
    private final StaffAccess access;

    @Transactional
    public StaffLeave markLeave(UserPrincipal caller, Long staffId, LocalDate date, String reason) {
        Long communityId = access.communityOf(staffId, caller);
        // One record per staff member and day, so a cancelled one is used again.
        StaffLeave leave = repo.findByStaffIdAndLeaveDate(staffId, date)
                .orElseGet(() -> StaffLeave.builder().communityId(communityId).staffId(staffId)
                        .leaveDate(date).status(CANCELLED).build());
        if (!communityId.equals(leave.getCommunityId()) || !CANCELLED.equals(leave.getStatus())) {
            throw new IllegalStateException("Leave is already recorded for this staff member on " + date);
        }
        leave.setResidentUserId(caller.getId());
        leave.setReason(reason);
        leave.setStatus(APPROVED);
        return repo.save(leave);
    }

    /** Leave in the given month, or in the current month up to today. */
    @Transactional(readOnly = true)
    public List<StaffLeave> getLeaves(UserPrincipal caller, Long staffId, YearMonth month) {
        Long communityId = access.communityOf(staffId, caller);
        LocalDate today = LocalDate.now();
        LocalDate from = month != null ? month.atDay(1) : today.withDayOfMonth(1);
        LocalDate to = month != null ? month.atEndOfMonth() : today;
        return repo.findByStaffIdAndCommunityIdAndLeaveDateBetweenOrderByLeaveDate(staffId, communityId, from, to);
    }

    @Transactional
    public void cancelLeave(UserPrincipal caller, Long id) {
        StaffLeave leave = repo.findById(id)
                .filter(l -> TenantAccessGuard.inSameCommunity(caller, l.getCommunityId()))
                .orElseThrow(() -> new ResourceNotFoundException("Leave not found: " + id));
        if (!caller.getId().equals(leave.getResidentUserId()) && !TenantAccessGuard.isManager(caller)) {
            throw new UnauthorizedActionException("Only the person who marked this leave or a manager can cancel it");
        }
        leave.setStatus(CANCELLED);
        repo.save(leave);
    }
}
