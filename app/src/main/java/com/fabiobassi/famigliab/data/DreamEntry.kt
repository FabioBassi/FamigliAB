package com.fabiobassi.famigliab.data

data class DreamEntry(
    val date: String,
    val person: Person,
    val title: String,
    val content: String
) : CsvData {
    override fun toCsvRow(): List<String> {
        return listOf(date, person.name, title, content)
    }

    companion object {
        fun fromCsvRow(row: List<String>): DreamEntry? {
            if (row.size < 3) return null
            return try {
                if (row.size == 3) {
                    // Migration: handle old format without title
                    DreamEntry(
                        date = row[0],
                        person = Person.valueOf(row[1]),
                        title = "",
                        content = row[2]
                    )
                } else {
                    DreamEntry(
                        date = row[0],
                        person = Person.valueOf(row[1]),
                        title = row[2],
                        content = row[3]
                    )
                }
            } catch (e: Exception) {
                null
            }
        }
    }
}
