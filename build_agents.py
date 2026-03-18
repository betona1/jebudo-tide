"""
제부도 바닷길 Android 앱 - Agent 팀 빌드 스크립트

5개 전문 에이전트가 병렬로 앱을 완성합니다:
  1. alarm-system  : AlarmReceiver, BootReceiver 구현
  2. ui-theme      : Color, Typography, Theme 구현
  3. ui-screens    : 4개 탭 화면 + ViewModel 구현
  4. ui-navigation : 네비게이션 + 알람 설정 Sheet 구현
  5. build-fixer   : 빌드 오류 수정 (마지막에 실행)
"""

import anyio
from claude_agent_sdk import query, ClaudeAgentOptions, AgentDefinition, ResultMessage, SystemMessage

PROJECT_DIR = "E:/app/jeburo"
PKG = "com.betona.jebudo"
SRC = f"{PROJECT_DIR}/app/src/main/java/com/betona/jebudo"

# ──────────────────────────────────────────────
#  기존 구현 현황 (에이전트에게 전달할 컨텍스트)
# ──────────────────────────────────────────────
EXISTING_FILES_CONTEXT = """
## 이미 구현된 파일들 (절대 수정하지 마세요, 참조만 하세요)

### 빌드 시스템
- build.gradle.kts (project + app) : Compose, Hilt, Room, Retrofit, Navigation
- gradle/libs.versions.toml : 버전 카탈로그
- settings.gradle.kts

### 데이터 모델 (com.betona.jebudo.data.model)
- TideEntry.kt : TideData, TideEntry (@JsonClass, Moshi)
- TideStatus.kt : NextAction, TideStatus (plain data class)
- TideAlarm.kt : Room @Entity "tide_alarms"
- WeatherData.kt : WeatherResponse, DailyWeather, DayWeather (weatherEmoji, weatherLabel 포함)
- Restaurant.kt : Restaurant, MenuItem
- Spot.kt : Spot

### 데이터 레이어
- data/local/TideDatabase.kt : Room DB (entities = [TideAlarm])
- data/local/AlarmDao.kt : 알람 CRUD Flow
- data/local/TideDataSource.kt : assets/ JSON 로딩 (Moshi)
- data/remote/WeatherApi.kt : Retrofit, Open-Meteo API (lat=37.09, lon=126.69)
- data/repository/TideRepository.kt : 물때 + 맛집 + 관광 데이터 (캐시)
- data/repository/AlarmRepository.kt : AlarmDao 래퍼
- data/repository/WeatherRepository.kt : getWeekForecast() -> List<DayWeather>

### DI
- di/AppModule.kt : Hilt @Module (Moshi, Room, Retrofit, AlarmDao, WeatherApi)

### 앱
- JebudoApp.kt : @HiltAndroidApp
- MainActivity.kt : @AndroidEntryPoint, enableEdgeToEdge, Compose setContent -> JebudoNavHost()

### 도메인
- domain/TideCalculator.kt : getTideStatus() (자정넘김 처리 포함), calcTriggerTimeMillis(), makeAlarmId(), formatSession()
- domain/SoundCatalog.kt : 32종 AlarmSound 카탈로그, SoundCategory enum, getById(), getByCategory()

### 알람 (부분 완성)
- alarm/AlarmScheduler.kt : AlarmManager 래퍼, schedule(), cancel() (Hilt @Singleton)

### AndroidManifest.xml
- 권한: INTERNET, POST_NOTIFICATIONS, SCHEDULE_EXACT_ALARM, USE_EXACT_ALARM, RECEIVE_BOOT_COMPLETED, VIBRATE, WAKE_LOCK, USE_FULL_SCREEN_INTENT
- JebudoApp, MainActivity, AlarmReceiver, BootReceiver 선언 완료

### 리소스
- res/raw/ : 32종 mp3 사운드 파일 (snake_case)
- assets/data/ : tides-2026.json, restaurant.json, spots.json
- res/values/strings.xml : app_name="제부도 바닷길", tab_home/calendar/restaurant/info
- res/values/themes.xml : Theme.JebudoTide (statusBarColor=#0D47A1)

### 패키지 구조
com.betona.jebudo/
├── data/model/      ← 6 파일 완성
├── data/local/      ← 3 파일 완성
├── data/remote/     ← 1 파일 완성
├── data/repository/ ← 3 파일 완성
├── domain/          ← 2 파일 완성
├── alarm/           ← AlarmScheduler만 완성 (AlarmReceiver, BootReceiver 미구현)
├── di/              ← 완성
├── ui/theme/        ← 비어있음
├── ui/navigation/   ← 비어있음
├── ui/home/         ← 비어있음
├── ui/calendar/     ← 비어있음
├── ui/restaurant/   ← 비어있음
├── ui/info/         ← 비어있음
├── ui/alarm/        ← 비어있음
├── JebudoApp.kt     ← 완성
└── MainActivity.kt  ← 완성 (JebudoNavHost() 호출)
"""

# ──────────────────────────────────────────────
#  디자인 가이드라인
# ──────────────────────────────────────────────
DESIGN_GUIDE = """
## 디자인 가이드라인

### 컬러 팔레트
- Primary: Sea 계열 (#0D47A1 진한남색, #1976D2 중간파랑, #BBDEFB 연한파랑)
- Accent: Sunset 계열 (#FF6F00 진한주황, #FFB74D 밝은주황)
- Status: 통행가능 #2E7D32(초록), 마감임박 #F9A825(노랑), 통행불가 #C62828(빨강)
- Surface: Light #FAFAFA, Dark #121212

### 타이포그래피 (기본 폰트, Pretendard 미포함 - 시스템 폰트 사용)
- 상태 텍스트: 32sp Bold
- 카운트다운: 28sp SemiBold
- 통행 시간: 22sp Bold
- 섹션 제목: 20sp SemiBold
- 본문: 16sp Regular
- 캡션: 14sp Regular

### Material 3 컴포넌트
- TopAppBar: CenterAlignedTopAppBar
- Card: ElevatedCard, 16dp radius
- NavigationBar: 하단 4탭 (아이콘 + 라벨)
- BottomSheet: ModalBottomSheet (알람 설정)
- FilterChip: 퀵알람 (30분전/10분전/5분전)

### 다크모드
- Material 3 darkColorScheme 적용
- isSystemInDarkTheme() 자동 감지
"""

# ──────────────────────────────────────────────
#  에이전트 정의
# ──────────────────────────────────────────────
AGENTS = {
    # ─── 에이전트 1: 알람 시스템 완성 ───
    "alarm-system": AgentDefinition(
        description="Android AlarmManager/BroadcastReceiver 전문가. AlarmReceiver와 BootReceiver를 구현한다.",
        prompt=f"""너는 Android 알람 시스템 전문가야.
패키지: {PKG}.alarm
경로: {SRC}/alarm/

{EXISTING_FILES_CONTEXT}

## 너의 임무: 2개 파일 생성

### 1. AlarmReceiver.kt
BroadcastReceiver. 알람 트리거 시 실행.
- Intent extras: alarm_id, sound_id, session(Int), type(String), target_time, date
- NotificationChannel "jebudo_tide_alarm" 생성 (IMPORTANCE_HIGH)
- NotificationCompat로 시스템 알림 표시 (제목: "제부도 바닷길 알림", 내용: "N차 통행 열림/마감 (HH:MM)")
- SoundCatalog.getById()로 사운드 찾아서 MediaPlayer.create()로 재생
- Vibrator로 진동 패턴 [0,300,100,300,100,300]
- Room DB에서 alarmDao.markFired(alarmId) 호출 (코루틴 사용)
- 탭하면 MainActivity로 이동하는 PendingIntent

### 2. BootReceiver.kt
부팅 후 알람 복구.
- ACTION_BOOT_COMPLETED 수신
- Room DB에서 getActiveAlarms() → 각각 AlarmScheduler.schedule() 호출
- CoroutineScope(Dispatchers.IO) 사용

주의: AlarmScheduler.kt는 이미 존재함 (Hilt @Singleton). BootReceiver는 Hilt 없이 Room.databaseBuilder로 직접 DB 접근.
AndroidManifest.xml에 이미 두 Receiver가 선언되어 있음.""",
        tools=["Read", "Write", "Edit", "Glob", "Grep"]
    ),

    # ─── 에이전트 2: UI 테마 ───
    "ui-theme": AgentDefinition(
        description="Jetpack Compose Material 3 테마 전문가. Color, Typography, Theme를 구현한다.",
        prompt=f"""너는 Jetpack Compose Material 3 테마 전문가야.
패키지: {PKG}.ui.theme
경로: {SRC}/ui/theme/

{EXISTING_FILES_CONTEXT}
{DESIGN_GUIDE}

## 너의 임무: 3개 파일 생성

### 1. Color.kt
Material 3 컬러 정의.
- lightColorScheme + darkColorScheme
- 바다(Sea) 계열 primary, sunset 계열 tertiary
- StatusOpen (#2E7D32), StatusClosingSoon (#F9A825), StatusClosed (#C62828), StatusAllday (#1565C0) 커스텀 컬러
- 패키지: {PKG}.ui.theme

### 2. Type.kt
Material 3 Typography 정의.
- displayLarge: 32sp Bold (상태 텍스트)
- headlineMedium: 28sp SemiBold (카운트다운)
- titleLarge: 22sp Bold (통행시간)
- titleMedium: 20sp SemiBold (섹션제목)
- bodyLarge: 16sp Regular (본문)
- bodyMedium: 14sp Regular (캡션)
- 시스템 기본 폰트 사용 (FontFamily.Default)

### 3. Theme.kt
JebudoTheme composable 함수.
- darkTheme: isSystemInDarkTheme() 기본값
- lightColorScheme / darkColorScheme 적용
- MaterialTheme(colorScheme, typography, content)
- 패키지: {PKG}.ui.theme""",
        tools=["Read", "Write", "Edit", "Glob", "Grep"]
    ),

    # ─── 에이전트 3: UI 화면들 ───
    "ui-screens": AgentDefinition(
        description="Jetpack Compose 화면 개발자. 4개 탭의 Screen + ViewModel을 구현한다.",
        prompt=f"""너는 Jetpack Compose 화면 개발 전문가야.
패키지: {PKG}.ui.*
경로: {SRC}/ui/

{EXISTING_FILES_CONTEXT}
{DESIGN_GUIDE}

## 너의 임무: 8개 파일 생성

### 1. ui/home/HomeViewModel.kt
@HiltViewModel.
- TideRepository, WeatherRepository, AlarmRepository, AlarmScheduler를 @Inject
- StateFlow<HomeUiState> 노출
- HomeUiState: todayEntry, yesterdayEntry, tideStatus, weekEntries, todayWeather, weekForecast
- 매 분 갱신 (while loop + delay(60_000))
- setQuickAlarm(session, type, offsetMinutes) : 알람 생성 → Room 저장 → AlarmScheduler.schedule()
- cancelAlarm(id) : AlarmScheduler.cancel() → Room 삭제

### 2. ui/home/HomeScreen.kt
@Composable. 홈 화면.
- LazyColumn: TideStatusCard → WeatherSummaryRow → WeekForecastRow → SafetyNotice
- TideStatusCard: 큰 상태 텍스트(32sp), 통행시간(22sp), 카운트다운(28sp), 색상으로 긴급도 표현
- 카운트다운: 남은시간 2시간+ 초록, 1시간이내 노랑, 30분이내 빨강+펄스
- QuickAlarmChips: FilterChip 3개 (30분전, 10분전, 5분전)
- WeekForecastRow: LazyRow, 7일 날짜 카드 (날씨이모지+최고기온+통행시간)
- SafetyNotice: "실제 통행시간은 기상에 따라 ±30분 차이날 수 있습니다" 안내

### 3. ui/calendar/CalendarViewModel.kt
@HiltViewModel.
- TideRepository, AlarmRepository를 @Inject
- StateFlow: currentYear, currentMonth, monthEntries, selectedEntry
- navigateMonth(delta), selectDate(dateStr)

### 4. ui/calendar/CalendarScreen.kt
@Composable. 월간 캘린더.
- 상단: ◀ yyyy년 M월 ▶ 네비게이션
- 7열 그리드 (일월화수목금토)
- 날짜 셀: 16sp, 오늘 강조 (primary 배경), 통행있는날 작은 도트
- 하단: 선택일 상세 (1차/2차 통행시간 + 알람 설정 버튼)
- 알람 버튼 터치 시 → AlarmSettingSheet 띄움

### 5. ui/restaurant/RestaurantViewModel.kt
@HiltViewModel.
- TideRepository를 @Inject
- StateFlow<Restaurant>

### 6. ui/restaurant/RestaurantScreen.kt
@Composable. 맛집 정보.
- 레스토랑 이름 + tagline 헤더
- 메뉴 리스트 (featured 항목 강조, 가격 포맷: "90,000원")
- 영업 정보: 시간, 주차, 평점
- 하단: "전화하기" + "길찾기" 큰 버튼 (Intent.ACTION_DIAL, Intent.ACTION_VIEW)

### 7. ui/info/InfoScreen.kt
@Composable. 관광 정보.
- TideRepository에서 spots 로드
- LazyColumn: 각 명소 카드 (emoji + name + desc + tip)
- ElevatedCard, 여유있는 패딩

### 8. ui/info/InfoViewModel.kt
@HiltViewModel.
- TideRepository를 @Inject
- StateFlow<List<Spot>>

중요:
- 모든 ViewModel은 dagger.hilt.android.lifecycle.HiltViewModel 사용
- 모든 Screen은 hiltViewModel() 로 ViewModel 주입
- Color 참조: {PKG}.ui.theme 패키지의 StatusOpen, StatusClosingSoon, StatusClosed, StatusAllday 사용
- 전화하기: Intent(Intent.ACTION_DIAL, Uri.parse("tel:031-357-6200"))
- 가격 포맷: NumberFormat.getNumberInstance(Locale.KOREA).format(price) + "원"
""",
        tools=["Read", "Write", "Edit", "Glob", "Grep"]
    ),

    # ─── 에이전트 4: 네비게이션 + 알람 설정 UI ───
    "ui-navigation": AgentDefinition(
        description="네비게이션, 알람 설정 Sheet, 사운드 선택기를 구현한다.",
        prompt=f"""너는 Jetpack Compose Navigation 전문가야.
패키지: {PKG}.ui.*
경로: {SRC}/ui/

{EXISTING_FILES_CONTEXT}
{DESIGN_GUIDE}

## 너의 임무: 3개 파일 생성

### 1. ui/navigation/AppNavigation.kt
@Composable JebudoNavHost 함수.
- Scaffold + NavigationBar (하단 4탭)
- 4개 탭: Home(Icons.Filled.Home), Calendar(Icons.Filled.CalendarMonth), Restaurant(Icons.Filled.Restaurant), Info(Icons.Filled.Place)
- NavHost with composable routes: "home", "calendar", "restaurant", "info"
- 각 route에서 해당 Screen composable 호출
- NavigationBar의 label: stringResource로 "홈","캘린더","맛집","관광"
- WindowInsets 처리 (시스템 바 패딩)
- 패키지: {PKG}.ui.navigation

### 2. ui/alarm/AlarmSettingSheet.kt
@OptIn(ExperimentalMaterial3Api::class)
ModalBottomSheet composable.
- 특정 날짜의 알람 설정 UI
- 파라미터: date(String), tideEntry(TideEntry), onDismiss, onSetAlarm(session, type, offsetMinutes, soundId)
- 4개 항목: 1차열림, 1차마감, 2차열림, 2차마감
- 각 항목: 시간 표시 + Slider (0~60분, step 5분) + 알람 ON/OFF Switch
- 사운드 선택 버튼 → SoundPickerDialog
- "알람 설정" 확인 버튼
- 패키지: {PKG}.ui.alarm

### 3. ui/alarm/SoundPickerDialog.kt
@Composable AlertDialog.
- SoundCatalog.sounds를 카테고리별로 표시
- SoundCategory 탭: 자연/종소리/디지털/멜로디 (ScrollableTabRow)
- 각 사운드: 이름 + 미리듣기 IconButton (MediaPlayer)
- 선택 시 soundId 반환
- 패키지: {PKG}.ui.alarm

중요:
- JebudoNavHost는 MainActivity에서 호출됨 (이미 구현)
- navigation-compose 라이브러리 사용
- 하단 네비게이션에서 현재 선택된 탭 상태 관리 (currentBackStackEntry)
- 탭 전환 시 popUpTo + launchSingleTop으로 백스택 관리
""",
        tools=["Read", "Write", "Edit", "Glob", "Grep"]
    ),

    # ─── 에이전트 5: 빌드 수정자 ───
    "build-fixer": AgentDefinition(
        description="Android 빌드 오류를 진단하고 수정하는 전문가. Gradle 빌드를 실행하고 오류를 고친다.",
        prompt=f"""너는 Android 빌드 오류 수정 전문가야.
프로젝트: {PROJECT_DIR}

{EXISTING_FILES_CONTEXT}

## 너의 임무
1. 먼저 모든 .kt 파일을 Glob으로 확인
2. import 누락, 타입 불일치, 패키지 오류 등을 파일을 읽어서 확인
3. 발견된 문제를 Edit으로 수정
4. 가능하면 `cd {PROJECT_DIR} && ./gradlew assembleDebug 2>&1` 로 빌드 시도
5. 빌드 에러 메시지를 분석하고 수정

특히 주의할 점:
- import 경로가 {PKG}.* 로 정확한지
- Hilt @Inject constructor 형식이 맞는지
- Compose @Composable 함수의 파라미터 타입이 맞는지
- Room, Moshi 어노테이션이 정확한지
- R.raw.* 리소스 참조가 실제 파일명과 일치하는지
""",
        tools=["Read", "Write", "Edit", "Glob", "Grep", "Bash"]
    ),
}


async def main():
    import sys, io
    sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')
    sys.stderr = io.TextIOWrapper(sys.stderr.buffer, encoding='utf-8', errors='replace')

    print("=" * 60)
    print("[JEBUDO] Android App - Agent Team Build")
    print("=" * 60)
    print()
    print("Agents:")
    print("  [1] alarm-system  : AlarmReceiver + BootReceiver")
    print("  [2] ui-theme      : Color + Type + Theme")
    print("  [3] ui-screens    : 4 Screens + ViewModels (8 files)")
    print("  [4] ui-navigation : NavHost + AlarmSheet + SoundPicker")
    print("  [5] build-fixer   : Build error diagnosis/fix")
    print()
    print("Starting...")
    print()

    async for message in query(
        prompt=f"""제부도 바닷길 Android 앱의 나머지 부분을 완성해줘.

프로젝트 경로: {PROJECT_DIR}
패키지: {PKG}

이미 구현된 것: 데이터 모델, 데이터 레이어, DI, 도메인 로직, AlarmScheduler
아직 구현 안 된 것: AlarmReceiver, BootReceiver, UI 전체 (테마, 네비게이션, 4개 화면)

## 실행 순서

### Phase 1 (병렬): 아래 4개 에이전트를 동시에 실행
- alarm-system : AlarmReceiver.kt, BootReceiver.kt 생성
- ui-theme : Color.kt, Type.kt, Theme.kt 생성
- ui-screens : HomeScreen/ViewModel, CalendarScreen/ViewModel, RestaurantScreen/ViewModel, InfoScreen/ViewModel 생성
- ui-navigation : AppNavigation.kt, AlarmSettingSheet.kt, SoundPickerDialog.kt 생성

### Phase 2: 빌드 검증
- build-fixer : 모든 파일 검토 → import 오류, 타입 불일치 수정 → Gradle 빌드 시도 → 에러 수정

4개 에이전트를 반드시 **동시에 병렬로** 실행해. Agent 도구 호출 4개를 한 번에 보내.
Phase 1이 끝나면 build-fixer를 실행해.
""",
        options=ClaudeAgentOptions(
            cwd=PROJECT_DIR,
            allowed_tools=["Read", "Write", "Edit", "Bash", "Glob", "Grep", "Agent"],
            permission_mode="acceptEdits",
            model="claude-opus-4-6",
            max_turns=50,
            agents=AGENTS,
        )
    ):
        if isinstance(message, ResultMessage):
            print()
            print("=" * 60)
            print("[DONE]")
            print("=" * 60)
            print()
            print(message.result)
        elif isinstance(message, SystemMessage):
            if message.subtype == "init":
                session_id = message.data.get("session_id", "")
                print(f"세션 ID: {session_id}")


if __name__ == "__main__":
    anyio.run(main)
