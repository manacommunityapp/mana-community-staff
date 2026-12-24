package com.manacommunity.staff;

import com.jayway.jsonpath.JsonPath;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.model.RolePermission;
import com.manacommunity.common.security.JwtTokenProvider;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.staff.entity.StaffAccessRule;
import com.manacommunity.staff.entity.StaffAffiliation;
import com.manacommunity.staff.entity.StaffLeave;
import com.manacommunity.staff.repository.StaffAccessRuleRepository;
import com.manacommunity.staff.repository.StaffLeaveRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sends real JWTs through the real security chain. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StaffAccessTest {

    private static final String RULES = "/api/staff/access-rules", LEAVE = "/api/staff/leave";
    private static final long COOK = 901, OUTSIDER = 902;

    @Autowired MockMvc mvc;
    @Autowired JwtTokenProvider tokens;
    @Autowired StaffAccessRuleRepository rules;
    @Autowired StaffLeaveRepository leaves;
    @Autowired EntityManager em;

    private Community own, other;
    private AppUser resident, neighbour, manager, guardManager, outsideAdmin, platformAdmin;

    @BeforeEach
    void people() {
        own = community("Own");
        other = community("Other");
        resident = user("resident", "MEMBER", own);
        neighbour = user("neighbour", "MEMBER", own);
        manager = user("manager", "FACILITY_MANAGER", own);
        guardManager = user("guards", "SECURITY", own);
        outsideAdmin = user("outside", "ADMIN", other);
        platformAdmin = user("platform", "SUPER_ADMIN", null);
        em.persist(RolePermission.builder().user(guardManager).role("SECURITY")
                .permissionKey("Manage Guards").build());
        em.persist(new StaffAffiliation(COOK, own.getId()));
        em.persist(new StaffAffiliation(OUTSIDER, other.getId()));
        em.flush();
    }

    @Test
    void onlyAccessTokensAreAccepted() throws Exception {
        call(GET, RULES + "/" + COOK, null, null, 401);
        call(POST, LEAVE, null, leave(COOK, "2026-12-01"), 401);
        mvc.perform(request(GET, RULES + "/" + COOK)
                .header("Authorization", "Bearer " + tokens.generateRefreshToken(resident))).andExpect(status().is(401));
        call(GET, "/actuator/metrics", null, null, 401);
        call(GET, "/actuator/metrics", manager, null, 403);
        call(GET, "/api/v1/staff/access-rules/" + COOK, resident, null, 200);
        call(GET, "/api/v1/staff/leave/" + COOK, resident, null, 200);
    }

    @Test
    void onlyManagersOfTheSocietyChangeAccessRules() throws Exception {
        call(POST, RULES, resident, rule(COOK, "MONDAY", "08:00", "18:00"), 403);
        call(POST, RULES, outsideAdmin, rule(COOK, "MONDAY", "08:00", "18:00"), 404);
        call(POST, RULES, manager, rule(OUTSIDER, "MONDAY", "08:00", "18:00"), 404);
        call(POST, RULES, manager, rule(999, "MONDAY", "08:00", "18:00"), 404);
        assertThat(rules.count()).isZero();

        Number id = idOf(call(POST, RULES, guardManager, rule(COOK, "MONDAY", "08:00", "18:00"), 201));
        assertThat(idOf(call(POST, RULES, manager, rule(COOK, "MONDAY", "09:00", "17:00"), 201))).isEqualTo(id);
        call(POST, RULES, platformAdmin, rule(COOK, "TUESDAY", "09:00", "17:00"), 201)
                .andExpect(jsonPath("$.communityId").value(own.getId()));
        call(GET, RULES + "/" + COOK, resident, null, 200)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].allowedFrom").value("09:00:00"));
        call(GET, RULES + "/" + COOK, outsideAdmin, null, 404);

        call(DELETE, RULES + "/" + id, resident, null, 403);
        call(DELETE, RULES + "/" + id, outsideAdmin, null, 404);
        assertThat(rules.findById(id.longValue()).orElseThrow().getIsActive()).isTrue();
        call(DELETE, RULES + "/" + id, manager, null, 204);
        call(GET, RULES + "/" + COOK, resident, null, 200).andExpect(jsonPath("$.length()").value(1));
        call(DELETE, RULES + "/9999", manager, null, 404);
    }

    @Test
    void aSocietyCanUndoARuleAnotherOneSetForItsStaff() throws Exception {
        StaffAccessRule planted = rules.saveAndFlush(StaffAccessRule.builder().communityId(other.getId()).staffId(COOK)
                .dayOfWeek("MONDAY").allowedFrom(LocalTime.of(3, 0)).allowedUntil(LocalTime.of(3, 1)).build());
        call(GET, RULES + "/" + COOK, manager, null, 200).andExpect(jsonPath("$[0].id").value(planted.getId()));
        call(DELETE, RULES + "/" + planted.getId(), outsideAdmin, null, 404);
        call(POST, RULES, manager, rule(COOK, "MONDAY", "08:00", "18:00"), 201)
                .andExpect(jsonPath("$.id").value(planted.getId()))
                .andExpect(jsonPath("$.communityId").value(own.getId()));
    }

    @Test
    void incompleteOrImpossibleRequestsAreRejected() throws Exception {
        call(POST, RULES, manager, rule(COOK, "MONDAY", "18:00", "08:00"), 400);
        call(POST, RULES, manager, rule(COOK, "SOMEDAY", "08:00", "18:00"), 400);
        call(POST, RULES, manager, "{\"staffId\":901,\"allowedFrom\":\"08:00\",\"allowedUntil\":\"18:00\"}", 400);
        call(POST, LEAVE, resident, "{\"staffId\":901}", 400);
        call(GET, LEAVE + "/" + COOK + "?month=december", resident, null, 400);
    }

    @Test
    void leaveStaysInsideTheSociety() throws Exception {
        call(POST, LEAVE, outsideAdmin, leave(COOK, "2026-12-01"), 404);
        Number id = idOf(call(POST, LEAVE, resident, leave(COOK, "2026-12-01"), 201)
                .andExpect(jsonPath("$.communityId").value(own.getId()))
                .andExpect(jsonPath("$.residentUserId").value(resident.getId())));
        call(GET, LEAVE + "/" + COOK + "?month=2026-12", neighbour, null, 200)
                .andExpect(jsonPath("$.length()").value(1));
        call(GET, LEAVE + "/" + COOK + "?month=2026-11", neighbour, null, 200)
                .andExpect(jsonPath("$.length()").value(0));
        call(GET, LEAVE + "/" + COOK + "?month=2026-12", outsideAdmin, null, 404);

        // A record another society left under the same staff id is not shown.
        leaves.saveAndFlush(StaffLeave.builder().communityId(other.getId()).staffId(COOK)
                .residentUserId(outsideAdmin.getId()).leaveDate(LocalDate.of(2026, 12, 2)).build());
        call(GET, LEAVE + "/" + COOK + "?month=2026-12", manager, null, 200)
                .andExpect(jsonPath("$.length()").value(1));

        call(DELETE, LEAVE + "/" + id, outsideAdmin, null, 404);
        call(DELETE, LEAVE + "/" + id, neighbour, null, 403);
        call(DELETE, LEAVE + "/" + id, resident, null, 204);
        call(DELETE, LEAVE + "/9999", resident, null, 404);
    }

    @Test
    void cancelledLeaveCanBeMarkedAgain() throws Exception {
        Number id = idOf(call(POST, LEAVE, resident, leave(COOK, "2026-12-01"), 201));
        call(POST, LEAVE, neighbour, leave(COOK, "2026-12-01"), 409);
        call(DELETE, LEAVE + "/" + id, manager, null, 204);
        call(POST, LEAVE, neighbour, leave(COOK, "2026-12-01"), 201)
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.residentUserId").value(neighbour.getId()));
        call(DELETE, LEAVE + "/" + id, resident, null, 403);
    }

    private ResultActions call(HttpMethod method, String path, AppUser caller, String body, int expected) throws Exception {
        MockHttpServletRequestBuilder call = request(method, path);
        if (caller != null) call.header("Authorization", "Bearer " + tokens.generateToken(caller));
        if (body != null) call.contentType("application/json").content(body);
        return mvc.perform(call).andExpect(status().is(expected));
    }

    private static Number idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String rule(long staffId, String day, String from, String until) {
        return "{\"staffId\":%d,\"dayOfWeek\":\"%s\",\"allowedFrom\":\"%s\",\"allowedUntil\":\"%s\"}"
                .formatted(staffId, day, from, until);
    }

    private static String leave(long staffId, String date) {
        return "{\"staffId\":%d,\"leaveDate\":\"%s\",\"reason\":\"Fever\"}".formatted(staffId, date);
    }

    private Community community(String name) {
        Community community = Community.builder().name(name).type("APARTMENT").active(true).build();
        em.persist(community);
        return community;
    }

    private AppUser user(String name, String role, Community community) {
        AppUser user = AppUser.builder().email(name + "@example.test").fullName(name).role(role)
                .phone(name).passwordHash("x")
                .dateOfBirth(LocalDate.of(1990, 1, 1)).gender("OTHER").community(community).build();
        em.persist(user);
        return user;
    }
}
