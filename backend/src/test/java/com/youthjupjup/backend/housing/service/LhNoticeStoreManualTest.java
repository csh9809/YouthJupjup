package com.youthjupjup.backend.housing.service;

import com.youthjupjup.backend.housing.entity.LhNotice;
import com.youthjupjup.backend.housing.repository.LhNoticeRawRepository;
import com.youthjupjup.backend.housing.repository.LhNoticeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// 실제 LH API와 로컬 DB를 쓰는 수동 확인용 테스트. 환경변수에 키가 있을 때만 실행된다.
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "LH_SERVICE_KEY", matches = ".+")
class LhNoticeStoreManualTest {

    @Autowired
    LhNoticeSyncService syncService;

    @Autowired
    LhNoticeStore store;

    @Autowired
    LhNoticeRepository noticeRepository;

    @Autowired
    LhNoticeRawRepository rawRepository;

    @Test
    void saveListTwice() {
        List<JsonNode> youthNotices = syncService.fetchYouthNotices(LocalDate.now());

        System.out.println("===== 첫 번째 저장 =====");
        List<LhNotice> first = store.saveList(youthNotices);
        long noticeCount = noticeRepository.count();

        System.out.println("===== 두 번째 저장 =====");
        List<LhNotice> second = store.saveList(youthNotices);

        System.out.println("받은 청년 공고 " + youthNotices.size() + "건");
        System.out.println("첫 번째: 상세 수집 대상 " + first.size() + "건, DB 공고 " + noticeCount + "건");
        System.out.println("두 번째: 상세 수집 대상 " + second.size() + "건, DB 공고 " + noticeRepository.count()
                + "건, 원본 " + rawRepository.count() + "건");

        assertThat(noticeRepository.count()).isEqualTo(noticeCount);
        assertThat(rawRepository.count()).isEqualTo(noticeCount);
    }

    @Test
    void syncTwice() {
        System.out.println("===== 첫 번째 sync =====");
        syncService.sync(LocalDate.now());

        System.out.println("===== 두 번째 sync =====");
        syncService.sync(LocalDate.now());

        long detailMissing = rawRepository.findAll().stream()
                .filter(raw -> raw.getDetailPayload() == null || raw.getSupplyPayload() == null)
                .count();
        System.out.println("===== 끝: 원본 " + rawRepository.count() + "건, 상세·공급정보 비어 있음 " + detailMissing + "건");
    }
}
