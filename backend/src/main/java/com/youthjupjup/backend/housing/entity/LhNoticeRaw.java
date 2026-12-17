package com.youthjupjup.backend.housing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "lh_notice_raw")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LhNoticeRaw {

    @Id
    @Column(name = "pan_id", length = 30)
    private String panId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "list_payload", nullable = false, columnDefinition = "jsonb")
    private String listPayload;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "detail_payload", columnDefinition = "jsonb")
    private String detailPayload;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "supply_payload", columnDefinition = "jsonb")
    private String supplyPayload;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    public LhNoticeRaw(String panId, String listPayload) {
        this.panId = panId;
        this.listPayload = listPayload;
        this.fetchedAt = Instant.now();
    }

    public void updateList(String listPayload) {
        this.listPayload = listPayload;
        this.fetchedAt = Instant.now();
    }

    public void updateDetail(String detailPayload, String supplyPayload) {
        this.detailPayload = detailPayload;
        this.supplyPayload = supplyPayload;
        this.fetchedAt = Instant.now();
    }

    public void clearDetail() {
        this.detailPayload = null;
        this.supplyPayload = null;
    }

}
