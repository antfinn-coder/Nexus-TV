package org.nexustv.networking

/** Aplikasi di TV yang bisa dibuka dari HP. */
data class TvApp(val packageName: String, val activity: String)

object TvApps {
    private val component = Regex("""^\s*([A-Za-z0-9_.]+)/([A-Za-z0-9_.$]+)\s*$""")

    private fun query(category: String) =
        "cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.$category"

    /** Entri TV (Leanback) didahulukan, lalu aplikasi biasa. */
    val queries = listOf(query("LEANBACK_LAUNCHER"), query("LAUNCHER"))

    fun parse(outputs: List<String>): List<TvApp> = outputs
        .flatMap { it.lineSequence().toList() }
        .mapNotNull { line -> component.find(line)?.let { TvApp(it.groupValues[1], it.groupValues[2]) } }
        .distinctBy { it.packageName }
        .sortedBy { it.packageName }

    fun open(app: TvApp): String = "am start -n ${TvCommands.quote("${app.packageName}/${app.activity}")}"
}
