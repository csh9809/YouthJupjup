package com.youthjupjup.backend.policy.entity;

import com.youthjupjup.backend.common.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "youth_policy")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class YouthPolicy extends BaseTimeEntity {

    @Id
    @Column(name = "plcy_no", length = 30)
    private String plcyNo; //정책번호

    @Column(name = "plcy_nm", nullable = false)
    private String plcyNm; //정책명

    @Column(name = "plcy_aprv_stts_cd", nullable = false, length = 10)
    private String plcyAprvSttsCd;  //승인상태코드

    @Column(name = "frst_reg_dt")
    private LocalDateTime frstRegDt; //최초 등록 일시

    @Column(name = "last_mdfcn_dt")
    private LocalDateTime lastMdfcnDt; //최종 수정 일시

    public YouthPolicy(String plcyNo, String plcyNm, String plcyAprvSttsCd,
                       LocalDateTime frstRegDt, LocalDateTime lastMdfcnDt) {
        this.plcyNo = plcyNo;
        this.plcyNm = plcyNm;
        this.plcyAprvSttsCd = plcyAprvSttsCd;
        this.frstRegDt = frstRegDt;
        this.lastMdfcnDt = lastMdfcnDt;
    }

    // 정책 수정 메서드
    public void update(String plcyNm, String plcyAprvSttsCd,
                       LocalDateTime frstRegDt, LocalDateTime lastMdfcnDt) {
        this.plcyNm = plcyNm;
        this.plcyAprvSttsCd = plcyAprvSttsCd;
        this.frstRegDt = frstRegDt;
        this.lastMdfcnDt = lastMdfcnDt;
    }
}