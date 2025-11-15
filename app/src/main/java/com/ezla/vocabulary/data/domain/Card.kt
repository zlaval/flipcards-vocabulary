package com.ezla.vocabulary.data.domain

import com.ezla.vocabulary.data.entity.DictionaryEntity
import com.ezla.vocabulary.data.entity.ProgressEntity
import com.ezla.vocabulary.data.entity.ReviewStatus

data class CardDTO(
    val progress: ProgressEntity,
    var word: DictionaryEntity,
) {
    fun isReview() = progress.status == ReviewStatus.REVIEW
}
