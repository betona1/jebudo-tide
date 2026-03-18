# 제부도 바닷길 - Android 네이티브 앱 기획서

## 1. 왜 안드로이드 네이티브인가?

| 문제 (현재 PWA) | 해결 (Android Native) |
|---|---|
| setTimeout → 앱 꺼지면 알람 불가 | **AlarmManager** → 앱 꺼져도 정확한 알람 |
| Web Notification → 불안정 | **NotificationChannel** → 시스템 알림 |
| 브라우저 오디오 제한 | **MediaPlayer** → 자유로운 사운드 재생 |
| 글씨 너무 작음 | **Material 3 Large Typography** 적용 |
| 구형폰 호환성 불확실 | **minSdk 24 (Android 7.0)** → 99%+ 커버 |

---

## 2. 기술 스택

| 항목 | 선택 | 이유 |
|------|------|------|
| **UI** | Jetpack Compose + Material 3 | 최신 트렌드, 선언형 UI |
| **언어** | Kotlin | Android 공식 언어 |
| **최소 SDK** | 24 (Android 7.0) | 구형폰 지원 |
| **타겟 SDK** | 35 (Android 15) | 최신 기능 활용 |
| **알람** | AlarmManager (Exact Alarm) | 앱 꺼져도 정시 알람 |
| **백그라운드** | BroadcastReceiver + Service | 알람 트리거 처리 |
| **로컬 DB** | Room | 알람 설정 영구 저장 |
| **날씨 API** | Open-Meteo (무료, 키 불필요) | 기존과 동일 |
| **네트워크** | Retrofit + Moshi | 표준 HTTP 클라이언트 |
| **물때 데이터** | assets/tides-2026.json | 앱 내장 (오프라인 OK) |
| **DI** | Hilt | 표준 의존성 주입 |
| **아키텍처** | MVVM + Clean Architecture | 유지보수 용이 |

---

## 3. 화면 구성 (4탭)

### 3.1 🏠 홈 (메인)

```
┌─────────────────────────────┐
│  ██ 제부도 바닷길 ██          │  ← 상단바 (앱명)
├─────────────────────────────┤
│                             │
│   🌊 현재 통행 가능 🌊       │  ← 상태 카드 (대형 텍스트)
│                             │
│   1차: 05:33 ~ 15:40        │  ← 오늘 통행 시간
│   2차: 18:44 ~ 04:11(+1)    │
│                             │
│   ⏱ 마감까지 2시간 33분      │  ← 카운트다운 (실시간)
│                             │
│   🔔 알람 설정               │  ← 알람 퀵버튼
│   [ 30분전 ] [ 10분전 ] [직접] │
│                             │
├─────────────────────────────┤
│  오늘 날씨                   │
│  ☀️ 18°C  💨 3m/s  🌅 18:32  │
├─────────────────────────────┤
│  📅 7일 예보 (가로 스크롤)     │
│  ┌───┐┌───┐┌───┐┌───┐       │
│  │3/18││3/19││3/20││3/21│    │
│  │☀18°││🌤16°││☁14°││🌧12°│   │
│  │5:33││6:12││7:01││7:55│    │
│  │~15 ││~14 ││~13 ││~12 │    │
│  └───┘└───┘└───┘└───┘       │
├─────────────────────────────┤
│  ⚠️ 안전 안내                │
│  실제 통행시간은 기상에 따라   │
│  ±30분 차이날 수 있습니다     │
└─────────────────────────────┘
│ 🏠홈  📅캘린더  🍽맛집  📍관광 │  ← 하단 네비게이션
└─────────────────────────────┘
```

**핵심 디자인 원칙:**
- 상태 텍스트: **28~32sp** (현재 PWA 대비 2배 크기)
- 통행 시간: **22sp Bold**
- 카운트다운: **24sp**, 색상으로 긴급도 표현
  - 🟢 2시간+ → 초록
  - 🟡 1시간 이내 → 노랑
  - 🔴 30분 이내 → 빨강 + 펄스 애니메이션
- 카드 간격: **16dp** (여유있는 레이아웃)
- 터치 영역: 최소 **48dp** (구형폰/큰 손가락 대응)

### 3.2 📅 물때 캘린더

```
┌─────────────────────────────┐
│  ◀  2026년 3월  ▶           │
├─일─월─화─수─목─금─토─────────┤
│     1   2   3   4   5   6   │
│  7  8   9  10  11  12  13   │
│ 14 15  16  17 [18] 19  20   │  ← 오늘 강조
│ 21 22  23  24  25  26  27   │
│ 28 29  30  31               │
├─────────────────────────────┤
│  3월 18일 (수) 상세           │  ← 선택일 상세
│                             │
│  1차 통행  05:33 ~ 15:40     │  🔔 알람
│  2차 통행  18:44 ~ 04:11     │  🔔 알람
│                             │
│  ☀️ 맑음  18°C / 8°C         │
│  🌅 06:23  🌇 18:32          │
└─────────────────────────────┘
```

**색상 코드:**
- 🟢 1차 통행 있는 날: 에메랄드 도트
- 🔵 2차 통행 있는 날: 블루 도트
- 🟣 종일 통행: 보라 배경
- 날짜 셀: **16sp** (읽기 쉽게)

### 3.3 🍽 낙조횟집

```
┌─────────────────────────────┐
│  🍽 낙조횟집                  │
│  "제부도 대표 횟집"            │
├─────────────────────────────┤
│  📸 [사진 슬라이더]           │
├─────────────────────────────┤
│  📋 메뉴                     │
│  ┌─────────────────────────┐ │
│  │ A코스 (2인)     60,000원 │ │
│  │ B코스 (3인)     80,000원 │ │
│  │ C코스 (4인)     90,000원 │ │
│  │ 모듬회 (소)     50,000원 │ │
│  │ 모듬회 (대)     70,000원 │ │
│  │ 바지락칼국수     10,000원 │ │
│  │ 해물라면         10,000원 │ │
│  └─────────────────────────┘ │
├─────────────────────────────┤
│  ℹ️ 정보                     │
│  🕐 11:00 ~ 21:00           │
│  🅿️ 주차 가능                │
│  ⭐ 4.2 / 5.0               │
├─────────────────────────────┤
│  📞 전화하기    📍 길찾기     │  ← 큰 액션 버튼
└─────────────────────────────┘
```

### 3.4 📍 관광 정보

```
┌─────────────────────────────┐
│  📍 제부도 관광명소            │
├─────────────────────────────┤
│  ┌─────────────────────────┐ │
│  │ 🌊 모세의 기적 바닷길     │ │
│  │ 하루 2번 열리는 2.3km    │ │
│  │ 바닷길, 제부도의 상징     │ │
│  │ 💡 물때 시간 꼭 확인!    │ │
│  └─────────────────────────┘ │
│  ┌─────────────────────────┐ │
│  │ 🦅 매바위                │ │
│  │ 서해 낙조 명소           │ │
│  │ 📍 서쪽 해안 도보 20분   │ │
│  └─────────────────────────┘ │
│  ┌─────────────────────────┐ │
│  │ 🐚 갯벌 체험             │ │
│  │ 조개캐기, 게잡기 체험     │ │
│  │ 🕐 물때에 따라 변동      │ │
│  └─────────────────────────┘ │
│  ... (총 7개 명소)           │
└─────────────────────────────┘
```

---

## 4. 알람 시스템 (핵심 기능)

### 4.1 구조

```
사용자가 알람 설정
    ↓
Room DB에 저장
    ↓
AlarmManager.setExactAndAllowWhileIdle() 등록
    ↓
앱 종료해도 OK
    ↓
시간 도달 → BroadcastReceiver 트리거
    ↓
NotificationChannel로 시스템 알림
    +
MediaPlayer로 사운드 재생
    +
Vibrator로 진동
```

### 4.2 알람 유형

| 유형 | 설명 | 예시 |
|------|------|------|
| **퀵 알람** | 원탭 설정 | "1차 열림 30분 전" |
| **커스텀 알람** | 분 단위 직접 설정 | "2차 열림 45분 전" |
| **반복 알람** | 매일 자동 알람 | "매일 첫 통행 30분 전" |

### 4.3 알람 사운드 (32종 유지)

기존 PWA의 32종 사운드 그대로 이관:
- 자연 (8종): 파도, 갈매기, 비, 바람 등
- 벨 (8종): 범종, 뱃고동, 풍경 등
- 디지털 (8종): 비프, 알림음, 핑 등
- 멜로디 (8종): 아침, 바다, 석양 등

### 4.4 권한 처리

```
앱 최초 실행 시:
1. POST_NOTIFICATIONS 권한 요청 (Android 13+)
2. SCHEDULE_EXACT_ALARM 권한 확인 (Android 12+)
3. 권한 거부 시 → 설정 화면 안내 다이얼로그
```

### 4.5 부팅 후 알람 복구

```
BOOT_COMPLETED BroadcastReceiver
    ↓
Room DB에서 활성 알람 전체 로드
    ↓
AlarmManager에 재등록
```

---

## 5. 디자인 시스템

### 5.1 컬러 팔레트

```
Primary (바다):
  #0D47A1  ← 진한 남색 (상단바, 주요 요소)
  #1976D2  ← 중간 파랑 (버튼, 링크)
  #BBDEFB  ← 연한 파랑 (배경 틴트)

Accent (석양):
  #FF6F00  ← 진한 주황 (강조, CTA)
  #FFB74D  ← 밝은 주황 (서브 강조)

Status:
  #2E7D32  ← 통행 가능 (초록)
  #F9A825  ← 마감 임박 (노랑)
  #C62828  ← 통행 불가 (빨강)

Surface:
  #FAFAFA  ← 배경 (라이트)
  #121212  ← 배경 (다크)
```

### 5.2 타이포그래피 (Pretendard)

| 용도 | 크기 | 굵기 | 비고 |
|------|------|------|------|
| 상태 텍스트 ("통행 가능") | **32sp** | Bold | 메인 시선 |
| 카운트다운 | **28sp** | SemiBold | 실시간 |
| 통행 시간 | **22sp** | Bold | 핵심 정보 |
| 섹션 제목 | **20sp** | SemiBold | |
| 본문 | **16sp** | Regular | 기본 텍스트 |
| 캡션/보조 | **14sp** | Regular | 부가 정보 |

> **기존 PWA 대비 전체적으로 1.5~2배 크기 증가**

### 5.3 Material 3 컴포넌트 활용

- **TopAppBar**: 앱명 + 스크롤 시 축소
- **Card**: 둥근 모서리 (16dp radius), 그림자
- **NavigationBar**: 하단 4탭 (아이콘 + 라벨)
- **BottomSheet**: 알람 상세 설정
- **DatePicker**: 캘린더 날짜 선택
- **Chip**: 퀵 알람 선택 (30분전/10분전/5분전)
- **Switch**: 알람 ON/OFF
- **Slider**: 분 단위 세밀 조정

### 5.4 다크모드 지원

- Material 3 Dynamic Color 자동 적용
- 시스템 설정 따라감 (수동 토글도 가능)

---

## 6. 프로젝트 구조

```
app/
├── build.gradle.kts
├── src/main/
│   ├── AndroidManifest.xml
│   ├── assets/
│   │   └── tides-2026.json          ← 물때 데이터
│   ├── res/
│   │   ├── raw/                     ← 32종 알람 사운드 (mp3)
│   │   ├── font/                    ← Pretendard 폰트
│   │   └── drawable/                ← 아이콘, 이미지
│   │
│   └── java/com/jebudo/tide/
│       ├── JebudoApp.kt             ← Application (Hilt)
│       │
│       ├── data/
│       │   ├── local/
│       │   │   ├── TideDatabase.kt       ← Room DB
│       │   │   ├── AlarmDao.kt           ← 알람 CRUD
│       │   │   └── TideDataSource.kt     ← JSON 파싱
│       │   ├── remote/
│       │   │   └── WeatherApi.kt         ← Open-Meteo Retrofit
│       │   ├── model/
│       │   │   ├── TideEntry.kt          ← 물때 데이터 모델
│       │   │   ├── TideAlarm.kt          ← 알람 모델
│       │   │   ├── WeatherData.kt        ← 날씨 모델
│       │   │   └── Restaurant.kt         ← 맛집 모델
│       │   └── repository/
│       │       ├── TideRepository.kt
│       │       ├── AlarmRepository.kt
│       │       └── WeatherRepository.kt
│       │
│       ├── domain/
│       │   ├── GetTideStatusUseCase.kt   ← 현재 통행 상태 계산
│       │   ├── ScheduleAlarmUseCase.kt   ← 알람 등록 로직
│       │   └── GetWeekForecastUseCase.kt ← 7일 예보
│       │
│       ├── alarm/
│       │   ├── AlarmScheduler.kt         ← AlarmManager 래퍼
│       │   ├── AlarmReceiver.kt          ← BroadcastReceiver
│       │   ├── AlarmService.kt           ← 포그라운드 서비스
│       │   ├── BootReceiver.kt           ← 부팅 후 알람 복구
│       │   └── SoundPlayer.kt           ← MediaPlayer 래퍼
│       │
│       ├── ui/
│       │   ├── theme/
│       │   │   ├── Color.kt
│       │   │   ├── Type.kt              ← Pretendard 적용
│       │   │   └── Theme.kt             ← Material 3 테마
│       │   ├── navigation/
│       │   │   └── AppNavigation.kt      ← 4탭 네비게이션
│       │   ├── home/
│       │   │   ├── HomeScreen.kt         ← 메인 화면
│       │   │   ├── HomeViewModel.kt
│       │   │   ├── TideStatusCard.kt     ← 상태 카드
│       │   │   ├── CountdownTimer.kt     ← 실시간 카운트다운
│       │   │   ├── QuickAlarmChips.kt    ← 퀵 알람 칩
│       │   │   ├── WeatherSummary.kt     ← 오늘 날씨
│       │   │   └── WeekForecastRow.kt    ← 7일 예보
│       │   ├── calendar/
│       │   │   ├── CalendarScreen.kt     ← 월간 캘린더
│       │   │   ├── CalendarViewModel.kt
│       │   │   └── DayDetailSheet.kt     ← 일별 상세 (BottomSheet)
│       │   ├── restaurant/
│       │   │   ├── RestaurantScreen.kt   ← 맛집 정보
│       │   │   └── RestaurantViewModel.kt
│       │   ├── info/
│       │   │   ├── InfoScreen.kt         ← 관광 정보
│       │   │   └── SpotCard.kt           ← 명소 카드
│       │   └── alarm/
│       │       ├── AlarmSettingSheet.kt  ← 알람 설정 BottomSheet
│       │       └── SoundPickerDialog.kt ← 사운드 선택
│       │
│       └── di/
│           ├── AppModule.kt             ← Hilt 모듈
│           └── DatabaseModule.kt
│
├── build.gradle.kts (project)
├── settings.gradle.kts
└── gradle/
    └── libs.versions.toml               ← 버전 카탈로그
```

---

## 7. 데이터 흐름

```
┌──────────────────────────────────────────────┐
│                    앱 시작                     │
├──────────────────────────────────────────────┤
│                                              │
│  assets/tides-2026.json                      │
│       ↓ (Moshi 파싱)                          │
│  TideDataSource                              │
│       ↓                                      │
│  TideRepository                              │
│       ↓                                      │
│  GetTideStatusUseCase                        │
│       ↓ (매 분 갱신)                           │
│  HomeViewModel (StateFlow)                   │
│       ↓                                      │
│  HomeScreen (Compose UI)                     │
│                                              │
│  ─────── 알람 설정 시 ───────                  │
│                                              │
│  사용자 터치                                   │
│       ↓                                      │
│  AlarmSettingSheet                            │
│       ↓                                      │
│  ScheduleAlarmUseCase                        │
│       ↓                                      │
│  Room DB 저장 + AlarmManager 등록             │
│       ↓                                      │
│  (앱 종료 가능)                               │
│       ↓                                      │
│  AlarmReceiver (시간 도달)                     │
│       ↓                                      │
│  NotificationManager + MediaPlayer           │
│                                              │
└──────────────────────────────────────────────┘
```

---

## 8. 기존 PWA 자산 재활용

| 자산 | 재활용 방식 |
|------|------------|
| `tides-2026.json` | 그대로 `assets/`에 복사 |
| `restaurant.json` | 그대로 `assets/`에 복사 |
| `spots.json` | 그대로 `assets/`에 복사 |
| 32종 사운드 (mp3) | `res/raw/`에 복사 |
| 물때 계산 로직 (tides.ts) | Kotlin으로 포팅 (자정 넘김 로직 포함) |
| Open-Meteo API 호출 | Retrofit으로 포팅 |
| 크롤러 (Python) | 그대로 유지 (JSON 생성용) |

---

## 9. 구현 우선순위

### Phase 1: 핵심 기능 (MVP)
1. ✅ 프로젝트 세팅 (Compose, Hilt, Room, Retrofit)
2. ✅ 물때 데이터 로딩 + 파싱
3. ✅ 홈 화면 (상태 카드 + 카운트다운)
4. ✅ **알람 시스템** (AlarmManager + Notification)
5. ✅ 하단 네비게이션

### Phase 2: 전체 기능
6. 📅 월간 캘린더
7. 🌤 날씨 연동
8. 🔔 알람 사운드 선택 (32종)
9. 🍽 맛집 페이지
10. 📍 관광 정보 페이지

### Phase 3: 마무리
11. 🌙 다크모드
12. 📱 부팅 시 알람 복구
13. 🔄 JSON 자동 업데이트 (년 1회)
14. 🎨 앱 아이콘 + 스플래시
15. 📦 Play Store 배포 준비

---

## 10. 핵심 권한 (AndroidManifest)

```xml
<!-- 알람 (필수) -->
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
<uses-permission android:name="android.permission.USE_EXACT_ALARM" />

<!-- 알림 (Android 13+) -->
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

<!-- 부팅 시 알람 복구 -->
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />

<!-- 진동 -->
<uses-permission android:name="android.permission.VIBRATE" />

<!-- 날씨 API -->
<uses-permission android:name="android.permission.INTERNET" />

<!-- 알람 사운드 재생 (잠금 화면) -->
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />
```

---

## 11. 주의사항

### 자정 넘김 처리 (기존 로직 핵심)
- `s2_close="04:11"`, `s2_open="18:44"` → 자정 넘김
- 새벽 3시 → 어제의 2차 통행이 아직 열려있는 상태
- **이 로직은 기존 tides.ts에서 정확히 포팅해야 함**

### AlarmManager 주의점
- Android 12+: `SCHEDULE_EXACT_ALARM` 권한 필요
- Android 14+: `USE_EXACT_ALARM` 권한 자동 부여 (시계/알람 앱)
- Doze 모드: `setExactAndAllowWhileIdle()` 사용
- 배터리 최적화 제외 안내 다이얼로그

### 물때 데이터 갱신
- 년 1회 JSON 교체 (Python 크롤러 유지)
- 앱 업데이트로 새 JSON 배포
- (향후) 서버에서 JSON 다운로드 기능 추가 가능
