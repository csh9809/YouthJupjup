package com.youthjupjup.backend.housing.service;

import com.youthjupjup.backend.housing.entity.LhNotice;
import com.youthjupjup.backend.housing.entity.LhNoticeRaw;
import com.youthjupjup.backend.housing.repository.LhNoticeRawRepository;
import com.youthjupjup.backend.housing.repository.LhNoticeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class LhNoticeStore {

    private static final DateTimeFormatter LH_DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    // lh_notice의 NOT NULL 컬럼과 같다. 하나라도 비면 저장할 수 없다
    private static final List<String> REQUIRED_FIELDS =
            List.of("PAN_ID", "PAN_NM", "UPP_AIS_TP_CD", "SPL_INF_TP_CD", "CCR_CNNT_SYS_DS_CD");

    private final LhNoticeRepository noticeRepository;
    private final LhNoticeRawRepository rawRepository;

    @Transactional
    public List<LhNotice> saveList(List<JsonNode> fetched) {
        List<JsonNode> items = fetched.stream().filter(this::hasRequiredFields).toList();
        List<String> panIds = items.stream().map(item -> text(item, "PAN_ID")).toList();
        Map<String, LhNotice> notices = noticeRepository.findAllById(panIds).stream()
                .collect(Collectors.toMap(LhNotice::getPanId, n -> n));
        Map<String, LhNoticeRaw> raws = rawRepository.findAllById(panIds).stream()
                .collect(Collectors.toMap(LhNoticeRaw::getPanId, r -> r));

        List<LhNotice> needDetail = new ArrayList<>();
        for (JsonNode item : items) {
            String panId = text(item, "PAN_ID");
            String panNm = text(item, "PAN_NM");
            String panSs = text(item, "PAN_SS");
            LocalDate clsgDt = parseDate(text(item, "CLSG_DT"));

            LhNotice notice = notices.get(panId);
            LhNoticeRaw raw = raws.get(panId);

            if (notice == null) {                               // 신규
                notice = noticeRepository.save(LhNotice.builder()
                        .panId(panId)
                        .panNm(panNm)
                        .uppAisTpCd(text(item, "UPP_AIS_TP_CD"))
                        .aisTpCd(text(item, "AIS_TP_CD"))
                        .splInfTpCd(text(item, "SPL_INF_TP_CD"))
                        .ccrCnntSysDsCd(text(item, "CCR_CNNT_SYS_DS_CD"))
                        .panSs(panSs)
                        .panNtStDt(parseDate(text(item, "PAN_NT_ST_DT")))
                        .clsgDt(clsgDt)
                        .cnpCdNm(text(item, "CNP_CD_NM"))
                        .dtlUrl(text(item, "DTL_URL"))
                        .build());
                needDetail.add(notice);
            } else {                                            // 기존
                boolean changed = notice.isChanged(panSs, clsgDt);
                notice.update(panNm, panSs, clsgDt);            // save() 없이 변경 감지
                if (changed && raw != null) {
                    raw.clearDetail();
                }
                if (changed || raw == null || raw.getDetailPayload() == null) {
                    needDetail.add(notice);
                }
            }

            if (raw == null) {
                rawRepository.save(new LhNoticeRaw(panId, item.toString()));
            } else {
                raw.updateList(item.toString());
            }
        }

        log.info("LH 공고 저장: 전체 {}건, 상세 수집 대상 {}건", items.size(), needDetail.size());
        return needDetail;
    }

    // 필수값이 빠진 공고는 한 건 때문에 전체가 롤백되지 않도록 건너뛴다
    // (NOT NULL 위반은 커밋할 때 터져서 반복문 안의 try-catch로는 막을 수 없다)
    private boolean hasRequiredFields(JsonNode item) {
        for (String field : REQUIRED_FIELDS) {
            if (text(item, field) == null) {
                log.warn("LH 공고 건너뜀: 필수값 {} 없음 (PAN_ID {})", field, text(item, "PAN_ID"));
                return false;
            }
        }
        return true;
    }

    // 빈 문자열은 null로 바꾼다
    private String text(JsonNode item, String field) {
        String value = item.path(field).asString();
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    // LH 날짜 "2026.12.30" → LocalDate. 비었거나 형식이 다르면 null
    private LocalDate parseDate(String value) {
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value, LH_DATE);
        } catch (DateTimeParseException e) {
            log.warn("LH 날짜 형식을 해석하지 못했습니다: {}", value);
            return null;
        }
    }

    @Transactional
    public void saveDetail(String panId, String detailPayload, String supplyPayload) {
        rawRepository.findById(panId)
                .ifPresent(raw -> raw.updateDetail(detailPayload, supplyPayload));
    }
}
