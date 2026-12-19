package io.github.jibrilfr.fahimtu.audio

/**
 * One row of « Sons hors ligne »: a pack, or several packs shown and managed as a single one.
 *
 * The sounds of the alphabet are two packs in the audio repository, because their licenses differ (the letter names are
 * under GFDL). For the user they are one thing: downloaded, stopped and deleted together.
 */
data class PackGroup(val packs: List<Pack>) {
    /** The identifier of the row: the one of its first pack. */
    val id: String get() = packs.first().id

    val size: Long get() = packs.sumOf { it.size }

    /** The packs to download: not on the phone yet, or with a newer version. */
    fun toDownload(installedVersion: (String) -> Int?): List<Pack> =
        packs.filter { p -> installedVersion(p.id)?.let { it < p.version } ?: true }

    /**
     * The state of the whole group, or null if nothing is happening. The progress counts all the packs by their size, the
     * ones already [installed] as done. An error only shows once nothing is downloading any more.
     */
    fun state(states: Map<String, DownloadState>, installed: (String) -> Boolean): DownloadState? {
        val active = packs.mapNotNull { states[it.id] }.filter { it.active }
        if (active.isEmpty()) return packs.firstNotNullOfOrNull { p -> states[p.id]?.takeIf { it.error != null } }
        if (packs.size == 1) return active.first()
        val done = packs.sumOf { p ->
            val state = states[p.id]
            p.size * when {
                state?.active == true -> state.progress.toDouble()
                installed(p.id) -> 1.0
                else -> 0.0
            }
        }
        return DownloadState(
            progress = if (size > 0) (done / size).toFloat() else 0f,
            active = true,
            waitingForWifi = active.all { it.waitingForWifi },
            offline = active.all { it.offline }
        )
    }

    companion object {
        /** The rows of the [catalog], in its order: the letter names join the Alphabet pack. */
        fun of(catalog: List<Pack>): List<PackGroup> =
            catalog.groupBy { if (it.id == Downloads.LETTER_NAMES) Downloads.ALPHABET else it.id }
                .values.map { packs -> PackGroup(packs.sortedBy { it.id == Downloads.LETTER_NAMES }) }
    }
}
