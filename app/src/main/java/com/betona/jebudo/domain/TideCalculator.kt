package com.betona.jebudo.domain

import com.betona.jebudo.data.model.NextAction
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.data.model.TideStatus
import java.util.Calendar

object TideCalculator {

    private fun toMins(time: String): Int {
        val parts = time.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    fun toDateStr(cal: Calendar = Calendar.getInstance()): String {
        val y = cal.get(Calendar.YEAR)
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$y-$m-$d"
    }

    /**
     * "HH:MM에 열려 다음 날 새벽까지 계속" 인 날은 데이터에 2차가 00:00~(다음날 닫힘) 으로 적힘.
     * 이 2차는 오늘이 아니라 다음 날 새벽 구간이므로 오늘 계산에서는 제외해야 함.
     */
    fun s2IsNextMorning(e: TideEntry): Boolean =
        e.s1Close == "23:59" && e.s2Open == "00:00" && !e.s2ToNext &&
            e.s2Close != null && e.s2Close != "23:59"

    fun getTideStatus(
        entry: TideEntry?,
        now: Calendar = Calendar.getInstance(),
        yesterdayEntry: TideEntry? = null
    ): TideStatus {
        if (entry == null) {
            return TideStatus(isOpen = false, status = "unknown", message = "물때 데이터 준비 중 (공개되면 자동 반영)")
        }

        if (entry.isAllday) {
            return TideStatus(isOpen = true, status = "allday", message = "오늘은 종일통행 가능합니다")
        }

        val currentMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val todayDate = entry.date

        // 1. 어제 s2 자정넘김 체크
        if (yesterdayEntry != null && yesterdayEntry.s2Open != null && yesterdayEntry.s2Close != null) {
            val ys2Open = toMins(yesterdayEntry.s2Open)
            val ys2Close = toMins(yesterdayEntry.s2Close)
            // 종일 열렸다가 오늘 새벽 닫히는 경우(1차 00:00~23:59, 2차 00:00~02:36)도 자정 넘김으로 처리
            val yWraps = ys2Close < ys2Open || s2IsNextMorning(yesterdayEntry)
            if (yWraps && currentMins <= ys2Close) {
                val remaining = ys2Close - currentMins
                return makeOpenStatus(
                    remaining,
                    "${yesterdayEntry.s2Open}~${yesterdayEntry.s2Close}",
                    NextAction("close", yesterdayEntry.s2Close, 2, yesterdayEntry.date)
                )
            }
        }

        // 2. 세션1 체크
        if (entry.s1Open != null && entry.s1Close != null) {
            val s1Open = toMins(entry.s1Open)
            val s1Close = toMins(entry.s1Close)
            if (currentMins in s1Open..s1Close) {
                val remaining = s1Close - currentMins
                return makeOpenStatus(
                    remaining,
                    "${entry.s1Open}~${entry.s1Close}",
                    NextAction("close", entry.s1Close, 1, todayDate)
                )
            }
        }

        // 3. 세션2 체크 (자정 넘김 포함)
        if (entry.s2Open != null && entry.s2Close != null && !s2IsNextMorning(entry)) {
            val s2Open = toMins(entry.s2Open)
            val s2Close = toMins(entry.s2Close)

            if (s2Close < s2Open) {
                // 자정 넘김
                if (currentMins >= s2Open) {
                    val remaining = (1440 - currentMins) + s2Close
                    return makeOpenStatus(
                        remaining,
                        "${entry.s2Open}~${entry.s2Close}",
                        NextAction("close", entry.s2Close, 2, todayDate)
                    )
                }
                // 어제 엔트리 없을 때 폴백
                if (yesterdayEntry == null && currentMins <= s2Close) {
                    val remaining = s2Close - currentMins
                    return makeOpenStatus(
                        remaining,
                        "${entry.s2Open}~${entry.s2Close}",
                        NextAction("close", entry.s2Close, 2, todayDate)
                    )
                }
            } else {
                if (currentMins in s2Open..s2Close) {
                    val remaining = s2Close - currentMins
                    val closeLabel = if (entry.s2ToNext) "익일" else entry.s2Close
                    return makeOpenStatus(
                        remaining,
                        "${entry.s2Open}~$closeLabel",
                        NextAction("close", closeLabel, 2, todayDate)
                    )
                }
            }
        }

        // 4. 닫혀 있음 → 다음 열림 찾기
        var nextOpen: String? = null
        var nextAction: NextAction? = null

        if (entry.s1Open != null && currentMins < toMins(entry.s1Open)) {
            nextOpen = entry.s1Open
            nextAction = NextAction("open", entry.s1Open, 1, todayDate)
        } else if (entry.s2Open != null && currentMins < toMins(entry.s2Open)) {
            nextOpen = entry.s2Open
            nextAction = NextAction("open", entry.s2Open, 2, todayDate)
        }

        return TideStatus(
            isOpen = false,
            status = "closed",
            message = "현재 바닷길이 닫혀 있습니다",
            nextOpen = nextOpen,
            nextAction = nextAction
        )
    }

    private fun makeOpenStatus(remaining: Int, sessionLabel: String, nextAction: NextAction?): TideStatus {
        val isSoon = remaining <= 30
        return TideStatus(
            isOpen = true,
            status = if (isSoon) "closing_soon" else "open",
            message = if (isSoon) "마감 ${remaining}분 전입니다" else "바닷길이 열려 있습니다",
            currentSession = sessionLabel,
            remainingMinutes = remaining,
            nextAction = nextAction
        )
    }

    fun formatSession(entry: TideEntry, sessionNum: Int): String {
        val open = if (sessionNum == 1) entry.s1Open else entry.s2Open
        val close = if (sessionNum == 1) entry.s1Close else entry.s2Close
        if (open == null && close == null) return "—"
        if (open == null) return "~$close"
        if (close == null) return "$open~"
        return "$open~$close"
    }

    fun calcTriggerTimeMillis(date: String, targetTime: String, offsetMinutes: Int): Long {
        val parts = date.split("-")
        val timeParts = targetTime.split(":")
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, parts[0].toInt())
            set(Calendar.MONTH, parts[1].toInt() - 1)
            set(Calendar.DAY_OF_MONTH, parts[2].toInt())
            set(Calendar.HOUR_OF_DAY, timeParts[0].toInt())
            set(Calendar.MINUTE, timeParts[1].toInt())
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        cal.add(Calendar.MINUTE, -offsetMinutes)
        return cal.timeInMillis
    }

    fun makeAlarmId(date: String, session: Int, type: String, offsetMinutes: Int): String {
        return "$date-s$session-$type-$offsetMinutes"
    }

    /**
     * 하루 중 바닷길이 막히는(통제) 시간대 목록 (HH:MM ~ HH:MM).
     * - 열림 구간(1차/2차) 사이의 빈 시간을 계산
     * - 닫힘 시각이 열림보다 이르면 자정을 넘겨 다음 날 닫히는 것으로 처리 (예: 19:35 ~ 05:30)
     * - prev(전날)의 2차가 자정을 넘기면 그 시간까지는 열림으로 처리
     */
    fun closedWindows(entry: TideEntry, prev: TideEntry? = null): List<Pair<String, String>> {
        if (entry.isAllday) return emptyList()
        val day = 24 * 60
        fun m(t: String) = toMins(t).let { if (t == "23:59") day else it }

        val open = mutableListOf<Pair<Int, Int>>()
        // 전날 밤에 열려 새벽에 닫히는 구간
        // - 일반: 2차 닫힘 < 2차 열림 (예: 19:35 ~ 05:30)
        // - 종일 열렸다가 다음 날 새벽 닫힘: 1차 00:00~23:59, 2차 00:00~02:36 형태
        if (prev != null && !prev.isAllday && !prev.s2ToNext && prev.s2Open != null && prev.s2Close != null) {
            val o = m(prev.s2Open); val c = m(prev.s2Close)
            if (c < o || s2IsNextMorning(prev)) open.add(0 to c)
        }
        val sessions = buildList {
            add(entry.s1Open to entry.s1Close)
            if (!s2IsNextMorning(entry)) add(entry.s2Open to entry.s2Close)
        }
        for ((o, c) in sessions) {
            if (o == null || c == null) continue
            val om = m(o); val cm = m(c)
            open.add(om to if (cm < om) day else cm)
        }
        if (open.none { it.second > it.first }) return emptyList()

        val result = mutableListOf<Pair<String, String>>()
        var cursor = 0
        for ((o, c) in open.sortedBy { it.first }) {
            if (o > cursor) result.add(fmt(cursor) to fmt(o))
            if (c > cursor) cursor = c
        }
        if (cursor < day) result.add(fmt(cursor) to "24:00")
        return result
    }

    private fun fmt(mins: Int) = "%02d:%02d".format(mins / 60, mins % 60)
}
