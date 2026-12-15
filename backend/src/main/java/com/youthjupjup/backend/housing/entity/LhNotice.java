package com.youthjupjup.backend.housing.entity;

import com.youthjupjup.backend.common.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "lh_notice")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LhNotice extends BaseTimeEntity {

    @Id
    @Column(name = "pan_id", length = 30)
    private String panId;

    @Column(name = "pan_nm", nullable = false)
    private String panNm;

    @Column(name = "upp_ais_tp_cd", nullable = false, length = 10)
    private String uppAisTpCd;

    @Column(name = "ais_tp_cd", length = 10)
    private String aisTpCd;

    @Column(name = "spl_inf_tp_cd", nullable = false, length = 10)
    private String splInfTpCd;

    @Column(name = "ccr_cnnt_sys_ds_cd", nullable = false, length = 10)
    private String ccrCnntSysDsCd;

    @Column(name = "pan_ss", length = 20)
    private String panSs;

    @Column(name = "pan_nt_st_dt")
    private LocalDate panNtStDt;

    @Column(name = "clsg_dt")
    private LocalDate clsgDt;

    @Column(name = "cnp_cd_nm", length = 50)
    private String cnpCdNm;

    @Column(name = "dtl_url")
    private String dtlUrl;

    @Builder
    private LhNotice(String panId, String panNm, String uppAisTpCd, String aisTpCd,
                     String splInfTpCd, String ccrCnntSysDsCd, String panSs,
                     LocalDate panNtStDt, LocalDate clsgDt, String cnpCdNm, String dtlUrl) {
        this.panId = panId;
        this.panNm = panNm;
        this.uppAisTpCd = uppAisTpCd;
        this.aisTpCd = aisTpCd;
        this.splInfTpCd = splInfTpCd;
        this.ccrCnntSysDsCd = ccrCnntSysDsCd;
        this.panSs = panSs;
        this.panNtStDt = panNtStDt;
        this.clsgDt = clsgDt;
        this.cnpCdNm = cnpCdNm;
        this.dtlUrl = dtlUrl;
    }

    public void update(String panNm, String panSs, LocalDate clsgDt) {
        this.panNm = panNm;
        this.panSs = panSs;
        this.clsgDt = clsgDt;
    }

    public boolean isChanged(String panSs, LocalDate clsgDt) {
        return !Objects.equals(this.panSs, panSs) || !Objects.equals(this.clsgDt, clsgDt);
    }

}
