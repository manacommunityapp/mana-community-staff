package com.manacommunity.staff.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/**
 * Which society a staff id belongs to. Read-only: the daily-help module owns this table. Its id is
 * the "staff id" of access rules and leave, and the one the gate checks access rules by.
 */
@Entity
@Immutable
@Table(name = "society_staff_affiliation")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class StaffAffiliation {

    @Id
    private Long id;

    @Column(name = "community_id", nullable = false)
    private Long communityId;
}
