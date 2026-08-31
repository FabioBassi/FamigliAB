package com.fabiobassi.famigliab.ui.features.dreams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.fabiobassi.famigliab.data.DreamEntry
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.file.CsvFileManager
import com.fabiobassi.famigliab.file.CsvFileType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DreamsViewModel(
    private val csvFileManager: CsvFileManager
) : ViewModel() {

    private val _dreamEntries = MutableStateFlow<List<DreamEntry>>(emptyList())
    val dreamEntries: StateFlow<List<DreamEntry>> = _dreamEntries.asStateFlow()

    private val _selectedDate = MutableStateFlow(Date())
    val selectedDate: StateFlow<Date> = _selectedDate.asStateFlow()

    val filteredDreams: StateFlow<List<DreamEntry>> = combine(_dreamEntries, _selectedDate) { entries, date ->
        val dateString = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(date)
        entries.filter { it.date == dateString }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadDreams()
    }

    fun selectDate(date: Date) {
        _selectedDate.value = date
    }

    private fun loadDreams() {
        viewModelScope.launch {
            val allDreams = csvFileManager.readData(
                type = CsvFileType.DREAMS,
                date = Date(),
                creator = DreamEntry.Companion::fromCsvRow
            )
            _dreamEntries.value = allDreams
        }
    }

    fun addOrUpdateDream(entry: DreamEntry, oldEntry: DreamEntry? = null) {
        viewModelScope.launch {
            val allDreams = csvFileManager.readData(
                type = CsvFileType.DREAMS,
                date = Date(),
                creator = DreamEntry.Companion::fromCsvRow
            ).toMutableList()

            if (oldEntry != null) {
                val index = allDreams.indexOfFirst { it == oldEntry }
                if (index != -1) {
                    allDreams[index] = entry
                } else {
                    allDreams.add(entry)
                }
            } else {
                allDreams.add(entry)
            }

            csvFileManager.writeData(CsvFileType.DREAMS, Date(), allDreams)
            loadDreams()
        }
    }

    fun deleteDream(entry: DreamEntry) {
        viewModelScope.launch {
            val allDreams = csvFileManager.readData(
                type = CsvFileType.DREAMS,
                date = Date(),
                creator = DreamEntry.Companion::fromCsvRow
            )
            val updatedDreams = allDreams.filter { it != entry }
            csvFileManager.writeData(CsvFileType.DREAMS, Date(), updatedDreams)
            loadDreams()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras
            ): T {
                val application =
                    checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                return DreamsViewModel(
                    CsvFileManager(application.applicationContext)
                ) as T
            }
        }
    }
}
