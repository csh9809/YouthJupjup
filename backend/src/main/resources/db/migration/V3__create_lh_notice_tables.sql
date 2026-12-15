CREATE TABLE lh_notice_raw (
                               pan_id          VARCHAR(30) PRIMARY KEY,
                               list_payload    JSONB       NOT NULL,
                               detail_payload  JSONB,
                               supply_payload  JSONB,
                               fetched_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE lh_notice (
                           pan_id              VARCHAR(30) PRIMARY KEY,
                           pan_nm              TEXT        NOT NULL,
                           upp_ais_tp_cd       VARCHAR(10) NOT NULL,
                           ais_tp_cd           VARCHAR(10),
                           spl_inf_tp_cd       VARCHAR(10) NOT NULL,
                           ccr_cnnt_sys_ds_cd  VARCHAR(10) NOT NULL,
                           pan_ss              VARCHAR(20),
                           pan_nt_st_dt        DATE,
                           clsg_dt             DATE,
                           cnp_cd_nm           VARCHAR(50),
                           dtl_url             TEXT,
                           created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
                           updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);