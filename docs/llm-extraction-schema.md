# LLM 자격요건 추출 결과 스키마 (초안)

> 상태: 초안 · 관련 이슈: #1 · 사용처: S4 정책 자격요건 구조화(A), S6 LH 신청자격 구조화(B), S23 추출 결과 검수

## 1. 목적

정책 원문과 LH 공고(신청자격 텍스트, 공고문 PDF)에서 LLM이 뽑은 자격 조건을 **같은 형식의 JSON**으로 저장한다.
정책과 LH가 같은 형식을 쓰면 인용 검증기, 관리자 검수 화면, 판정 코드를 하나로 만들 수 있다.

## 2. 판정 흐름에서의 위치

```
① 원문 ──LLM──▶ 추출 결과 JSON (이 문서)     공고·정책당 한 번 생성, DB에 저장
                  "이 공고에는 이런 조건이 있다"
② 추출 결과 + 회원 프로필 ──▶ ConditionResult  화면을 볼 때마다 계산, 저장하지 않음
                  "이 회원은 이 조건을 충족한다"
③ ConditionResult 목록 ──▶ VerdictCalculator ──▶ Verdict(배지)
```

| | 추출 결과 JSON (①) | `ConditionResult` (②) |
| --- | --- | --- |
| 만드는 주체 | LLM | 판정 코드 |
| 회원 정보 | 모름 | 앎 |
| 충족 여부(`status`) | 없음 | 있음 |
| 순위(`rank`) | 있음 | 없음 (LH 판정 결과에서 따로 다룸) |
| 판정용 값(`value`) | 있음 | 없음 |
| 저장 | DB 저장 | 저장 안 함 |

## 3. 형식

### 최상위

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `targetType` | string | 정책만 | 정책의 지원 대상 유형. `INDIVIDUAL`(개인) / `FOUNDER`(창업자) / `COMPANY`(기업). LH 공고는 `null` |
| `conditions` | array | ⭕ | 신청 자격 조건 목록 |
| `exclusions` | array | ❌ | 참여 제한 대상 목록 (예: 타 사업 수혜자 제외). 항목 형식은 `conditions`와 같음 |

### 조건 항목 (`conditions[]`, `exclusions[]`)

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `type` | string | ⭕ | 조건 종류. 4절의 값 중 하나. 목록에 없으면 `OTHER` |
| `description` | string | ⭕ | 조건 요약. 예: "만 19~39세" |
| `value` | object | ❌ | 판정에 쓸 값. 종류별 형식은 4절. 원문에서 값을 확정할 수 없으면 `null` |
| `quote` | string | ⭕ | 근거 문장. **원문에 글자 그대로 있는 문장**이어야 한다 ([추출-원문인용필수]) |
| `quoteSource` | string | ⭕ | 인용 출처. `POLICY_TEXT` / `LH_ELIGIBILITY_TEXT` / `LH_NOTICE_PDF` (`QuoteSource` enum과 같은 값) |
| `question` | string | ❌ | 회원에게 물을 확인 질문. 예/아니오로 답할 수 있는 문장 |
| `rank` | number | ❌ | LH 순위 조건이면 1~3. 정책과 LH 공통신청자격은 `null` |

## 4. 조건 종류(`type`)와 판정용 값(`value`)

> 회의에서 확정 예정. 프로필 항목과 1:1로 맞춰서, 조건마다 비교할 프로필 항목이 정해지게 한다.

| `type` | 의미 | 비교할 프로필 항목 | `value` 예시 |
| --- | --- | --- | --- |
| `AGE` | 나이 | 생년월일 | `{"minAge": 19, "maxAge": 39}` |
| `BIRTH_DATE` | 출생일 범위 | 생년월일 | `{"from": "1987-01-02", "to": "2007-01-01"}` |
| `REGION` | 거주 지역 | 거주 시군구 | `{"names": ["서울특별시 강남구"]}` |
| `MARRIAGE` | 혼인 | 결혼 여부 | `{"married": false}` |
| `EMPLOYMENT` | 취업 상태 | 취업 상태 | `{"allowed": ["미취업자"]}` |
| `EDUCATION` | 학력 | 학력 | `{"allowed": ["대학 재학"]}` |
| `MAJOR` | 전공 | 전공 | `{"allowed": ["공학계열"]}` |
| `INCOME` | 소득 | 본인·가구 월평균소득 | `{"scope": "HOUSEHOLD", "percentOfMedian": 100}` |
| `ASSET` | 자산 | 총자산 | `{"standardName": "행복주택(청년) 자산기준"}` 또는 `{"maxAmount": 251000000}` |
| `CAR_VALUE` | 자동차가액 | 자동차가액 | `{"maxAmount": 37080000}` |
| `HOMELESS` | 무주택 | 무주택 여부 | `null` |
| `HOUSEHOLD_HEAD` | 세대주 | 세대주 여부 | `null` |
| `HOUSEHOLD_SIZE` | 가구원 수 | 가구원 수 | `{"max": 1}` |
| `STUDENT` | 대학생 | 대학생 여부 | `null` |
| `RECENT_GRADUATE` | 졸업·중퇴 후 2년 이내 | 졸업 후 2년 이내 여부 | `null` |
| `PARENT_INCOME` | 부모 소득 | 부모 월평균소득 | `{"percentOfMedian": 100}` |
| `PARENT_ASSET` | 부모 자산 | 부모 자산 | `{"standardName": "국민임대 자산기준"}` |
| `SPECIAL_STATUS` | 특화 요건 | 특화 요건 | `{"allowed": ["기초생활수급자", "한부모가족"]}` |
| `NEAR_POOR` | 차상위계층 | 차상위계층 여부 | `null` |
| `GENDER` | 성별 | 성별 | `{"allowed": ["FEMALE"]}` |
| `OTHER` | 위 목록에 없는 조건 | 없음 | `null` |

- `value`가 `null`이면 판정 코드는 해당 조건을 **확인 필요**로 본다.
- `OTHER`는 비교할 프로필 항목이 없으므로 항상 **확인 필요**로 판정하고, `question`으로 AI 상담 확인 질문을 만든다.
- 금액 단위는 원, 비율 기준(도시근로자 가구당 월평균소득 등)은 회의에서 확정한다.

## 5. 예시

### 5.1 정책 (예시 문장은 설명용)

```json
{
  "targetType": "INDIVIDUAL",
  "conditions": [
    {
      "type": "HOMELESS",
      "description": "무주택자",
      "value": null,
      "quote": "신청일 현재 무주택자인 청년",
      "quoteSource": "POLICY_TEXT",
      "question": "현재 본인 명의의 주택이 없나요?",
      "rank": null
    },
    {
      "type": "OTHER",
      "description": "부모와 별도 거주",
      "value": null,
      "quote": "부모와 별도로 거주하는 자",
      "quoteSource": "POLICY_TEXT",
      "question": "부모님과 따로 살고 있나요?",
      "rank": null
    }
  ],
  "exclusions": [
    {
      "type": "OTHER",
      "description": "동일 사업 기수혜자 제외",
      "value": null,
      "quote": "기존 수혜자는 신청할 수 없음",
      "quoteSource": "POLICY_TEXT",
      "question": "이전에 이 지원을 받은 적이 있나요?",
      "rank": null
    }
  ]
}
```

### 5.2 LH 청년매입임대 (예시 문장은 설명용)

```json
{
  "targetType": null,
  "conditions": [
    {
      "type": "HOMELESS",
      "description": "무주택자",
      "value": null,
      "quote": "무주택자로서 미혼인 자",
      "quoteSource": "LH_ELIGIBILITY_TEXT",
      "question": "현재 본인 명의의 주택이 없나요?",
      "rank": null
    },
    {
      "type": "BIRTH_DATE",
      "description": "1987.1.2 ~ 2007.1.1 출생",
      "value": { "from": "1987-01-02", "to": "2007-01-01" },
      "quote": "1987.1.2. ~ 2007.1.1. 사이 출생자",
      "quoteSource": "LH_ELIGIBILITY_TEXT",
      "question": null,
      "rank": null
    },
    {
      "type": "SPECIAL_STATUS",
      "description": "수급자·한부모가족·차상위계층",
      "value": { "allowed": ["기초생활수급자", "한부모가족", "차상위계층"] },
      "quote": "생계·의료·주거급여 수급자 가구, 한부모가족, 차상위계층",
      "quoteSource": "LH_ELIGIBILITY_TEXT",
      "question": null,
      "rank": 1
    },
    {
      "type": "PARENT_INCOME",
      "description": "본인과 부모 소득 합계 100% 이하",
      "value": { "percentOfMedian": 100 },
      "quote": "본인과 부모의 월평균소득 합계가 전년도 도시근로자 가구원수별 가구당 월평균소득 100% 이하",
      "quoteSource": "LH_ELIGIBILITY_TEXT",
      "question": null,
      "rank": 2
    }
  ],
  "exclusions": []
}
```

## 6. 규칙

1. `quote`는 원문에 글자 그대로 있어야 한다. 서버의 인용 검증기가 원문에 없는 인용을 걸러내고, 걸러진 조건은 저장하지 않고 검수 대상으로 남긴다 ([인용-원문검증], [추출-원문인용필수]).
2. 조건 하나에 인용 하나. 여러 문장에 걸친 조건은 가장 핵심인 문장 하나를 인용한다.
3. 원문에 없는 조건을 추측해서 만들지 않는다.
4. `value`를 확정할 수 없으면 추측하지 말고 `null`로 둔다.
5. LH 공고에서 공통신청자격은 `rank: null`, 순위별 조건은 `rank`에 순위를 넣는다. 배지는 공통신청자격으로만 계산한다 ([주거-순위표시]).
6. 추출 결과 전체가 비어 있으면 판정은 **조건부**로 한다 (회의에서 확정).

## 7. 회의에서 정할 것

- [ ] `type` 목록 확정과 enum(`ConditionType`) 추가 여부
- [ ] `value` 형식 확정, 특히 소득 비율 기준과 금액 단위
- [ ] `exclusions`를 따로 둘지, `conditions`에 넣고 표시만 할지
- [ ] DB 저장 방식 (PostgreSQL `jsonb` 컬럼 등)
