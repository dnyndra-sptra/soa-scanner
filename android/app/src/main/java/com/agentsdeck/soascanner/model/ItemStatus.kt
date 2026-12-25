package com.agentsdeck.soascanner.model

enum class ItemStatus(val label: String) {
    BELUM("BELUM"),
    KURANG("KURANG"),
    PAS("PAS"),
    LEBIH("LEBIH"),
    TIDAK_DI_LIST("TIDAK DI LIST");

    companion object {
        fun of(scanned: Int, target: Int): ItemStatus = when {
            scanned <= 0 -> BELUM
            scanned == target -> PAS
            scanned < target -> KURANG
            else -> LEBIH
        }
    }
}
