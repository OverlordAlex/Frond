package com.itsabugnotafeature.planttracker.data.entity

import androidx.annotation.StringRes
import com.itsabugnotafeature.planttracker.R

enum class Toxicity(@param:StringRes val labelResId: Int) {
    UNKNOWN(R.string.toxicity_unknown),
    NON_TOXIC(R.string.toxicity_non_toxic),
    DO_NOT_INGEST(R.string.toxicity_do_not_ingest),
    TOXIC(R.string.toxicity_toxic);

    companion object {
        fun fromDbValue(value: String?): Toxicity =
            entries.find { it.name == value } ?: UNKNOWN
    }
}
