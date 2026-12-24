package com.manacommunity.staff.security;

import com.manacommunity.common.exception.ResourceNotFoundException;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.staff.entity.StaffAffiliation;
import com.manacommunity.staff.repository.StaffAffiliationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Who may see and change the records of a staff member. */
@Component
@RequiredArgsConstructor
public class StaffAccess {

    /** The permission behind the portal's guard management screens. */
    private static final String MANAGE_GUARDS = "Manage Guards";

    private final StaffAffiliationRepository affiliations;

    /**
     * The society the staff member works in. Staff of another society are reported as missing, so
     * that ids reveal nothing.
     */
    public Long communityOf(Long staffId, UserPrincipal caller) {
        return affiliations.findById(staffId)
                .map(StaffAffiliation::getCommunityId)
                .filter(communityId -> TenantAccessGuard.inSameCommunity(caller, communityId))
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found: " + staffId));
    }

    /** Access rules decide who the gate lets in, so residents may not change them. */
    public void assertCanManageRules(UserPrincipal caller) {
        boolean managesGuards = caller.getAuthorities().stream()
                .anyMatch(authority -> MANAGE_GUARDS.equals(authority.getAuthority()));
        if (!managesGuards && !TenantAccessGuard.isManager(caller)) {
            throw new UnauthorizedActionException("Access denied: only managers can change staff access rules");
        }
    }
}
