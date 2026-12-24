package com.manacommunity.staff;

import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.staff.entity.StaffAccessRule;
import com.manacommunity.staff.repository.StaffAccessRuleRepository;
import com.manacommunity.staff.security.StaffAccess;
import com.manacommunity.staff.service.StaffAccessRuleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffAccessRuleServiceTest {

    @Mock
    private StaffAccessRuleRepository repo;

    @Mock
    private StaffAccess access;

    @InjectMocks
    private StaffAccessRuleService service;

    private static final UserPrincipal CALLER = new UserPrincipal(5L, "m@example.test", null, List.of());

    private StaffAccessRule rule;

    @BeforeEach
    void setUp() {
        rule = StaffAccessRule.builder()
                .id(1L)
                .communityId(10L)
                .staffId(101L)
                .dayOfWeek("MONDAY")
                .allowedFrom(LocalTime.of(8, 0))
                .allowedUntil(LocalTime.of(18, 0))
                .isActive(true)
                .build();
    }

    @Test
    void testSetRule_newRule() {
        when(repo.findByStaffIdAndDayOfWeek(101L, "MONDAY")).thenReturn(Optional.empty());
        when(repo.save(any(StaffAccessRule.class))).thenReturn(rule);

        StaffAccessRule result = service.setRule(CALLER, 101L, DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(18, 0));

        assertNotNull(result);
        assertEquals("MONDAY", result.getDayOfWeek());
        verify(repo).save(any(StaffAccessRule.class));
    }

    @Test
    void testSetRule_updateExisting() {
        when(repo.findByStaffIdAndDayOfWeek(101L, "MONDAY")).thenReturn(Optional.of(rule));
        when(repo.save(any(StaffAccessRule.class))).thenReturn(rule);

        StaffAccessRule result = service.setRule(CALLER, 101L, DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0));

        assertNotNull(result);
        verify(repo).save(rule);
    }

    @Test
    void testGetRules() {
        when(repo.findByStaffIdAndIsActiveTrueOrderByDayOfWeek(101L)).thenReturn(List.of(rule));

        List<StaffAccessRule> results = service.getRules(101L, CALLER);

        assertEquals(1, results.size());
        assertEquals(101L, results.get(0).getStaffId());
    }

    @Test
    void testIsAccessAllowed_withinWindow() {
        when(repo.findByStaffIdAndDayOfWeek(101L, "MONDAY")).thenReturn(Optional.of(rule));

        boolean allowed = service.isAccessAllowed(101L, "MONDAY", LocalTime.of(12, 0));
        assertTrue(allowed);
    }

    @Test
    void testIsAccessAllowed_outsideWindow() {
        when(repo.findByStaffIdAndDayOfWeek(101L, "MONDAY")).thenReturn(Optional.of(rule));

        boolean allowed = service.isAccessAllowed(101L, "MONDAY", LocalTime.of(20, 0));
        assertFalse(allowed);
    }

    @Test
    void testIsAccessAllowed_noRule_defaultsToTrue() {
        when(repo.findByStaffIdAndDayOfWeek(101L, "SUNDAY")).thenReturn(Optional.empty());

        boolean allowed = service.isAccessAllowed(101L, "SUNDAY", LocalTime.of(14, 0));
        assertTrue(allowed);
    }

    @Test
    void testDeleteRule() {
        when(repo.findById(1L)).thenReturn(Optional.of(rule));
        when(repo.save(rule)).thenReturn(rule);

        service.deleteRule(1L, CALLER);

        assertFalse(rule.getIsActive());
        verify(repo).save(rule);
    }
}
