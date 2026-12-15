CREATE TABLE youth_policy_raw (
                                  plcy_no     VARCHAR(30) PRIMARY KEY,
                                  payload     JSONB       NOT NULL,
                                  fetched_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE youth_policy (
                              plcy_no            VARCHAR(30) PRIMARY KEY,
                              plcy_nm            TEXT        NOT NULL,
                              plcy_aprv_stts_cd  VARCHAR(10) NOT NULL,
                              frst_reg_dt        TIMESTAMP,
                              last_mdfcn_dt      TIMESTAMP,
                              created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
                              updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);