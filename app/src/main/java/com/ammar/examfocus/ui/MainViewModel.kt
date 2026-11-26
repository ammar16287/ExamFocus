package com.ammar.examfocus.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ammar.examfocus.checkin.CheckInScheduler
import com.ammar.examfocus.data.AppRepository
import com.ammar.examfocus.data.AppSettings
import com.ammar.examfocus.data.Exam
import com.ammar.examfocus.data.Friend
import com.ammar.examfocus.data.Stats
import com.ammar.examfocus.focus.FocusTimer
import com.ammar.examfocus.focus.TimerState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AppRepository.get(app)

    /** Null until DataStore has loaded, so we never flash onboarding at returning users. */
    val settings: StateFlow<AppSettings?> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val stats: StateFlow<Stats> = repo.stats.stateIn(viewModelScope, SharingStarted.Eagerly, Stats.EMPTY)
    val exams: StateFlow<List<Exam>> = repo.exams.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val friends: StateFlow<List<Friend>> = repo.friends.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val timer: StateFlow<TimerState> = FocusTimer.state

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repo.updateSettings(transform) }
    }

    fun finishOnboarding(name: String) = updateSettings {
        it.copy(displayName = name.trim().take(30), onboarded = true)
    }

    fun setCheckInHours(hours: Int) {
        updateSettings { it.copy(checkInHours = hours) }
        CheckInScheduler.schedule(getApplication(), hours, replace = true)
    }

    fun sendTestCheckIn() = CheckInScheduler.sendTest(getApplication())

    fun toggleBlocked(pkg: String) = updateSettings {
        val set = it.blockedPackages.toMutableSet()
        if (!set.add(pkg)) set.remove(pkg)
        it.copy(blockedPackages = set)
    }

    fun setBlocked(packages: Set<String>) = updateSettings { it.copy(blockedPackages = packages) }

    fun addExam(subject: String, date: LocalDate) {
        viewModelScope.launch { repo.addExam(subject, date) }
    }

    fun removeExam(id: Long) {
        viewModelScope.launch { repo.removeExam(id) }
    }

    fun addFriend(friend: Friend) {
        viewModelScope.launch { repo.upsertFriend(friend) }
    }

    fun removeFriend(name: String) {
        viewModelScope.launch { repo.removeFriend(name) }
    }

    fun resetHistory() {
        viewModelScope.launch { repo.resetHistory() }
    }
}
