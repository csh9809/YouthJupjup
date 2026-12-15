package com.youthjupjup.backend.policy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "youth_policy_raw")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) //PROTECTED로 우리 코드가 실수로 빈 객체를 만들지 못하게 막습니다.
public class YouthPolicyRaw {

    @Id
    @Column(name = "plcy_no", length = 30)
    private String plcyNo;

    @JdbcTypeCode(SqlTypes.JSON) // 이 문자열을 DB에 JSON 타입으로 저장하라고 하이버네이트에 알려줌
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload; //원본 json 내용을 담는 필드

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt; //이 정책을 API에서 가져온 시각

    public YouthPolicyRaw(String plcyNo, String payload) {
        this.plcyNo = plcyNo;
        this.payload = payload;
        this.fetchedAt = Instant.now();
    }

    public void updatePayload(String payload) {
        this.payload = payload;
        this.fetchedAt = Instant.now();
    }
}
