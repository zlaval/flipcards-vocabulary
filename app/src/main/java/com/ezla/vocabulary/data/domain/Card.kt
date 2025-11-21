package com.ezla.vocabulary.data.domain

import com.ezla.vocabulary.data.entity.DictionaryEntity
import com.ezla.vocabulary.data.entity.ProgressEntity
import com.ezla.vocabulary.data.entity.ReviewStatus

data class CardDTO(
    val progress: ProgressEntity,
    val frontWord: DictionaryEntity,
    val backWord: DictionaryEntity,
    val choices: List<String> = emptyList(),
) {
    fun isReview() = progress.status == ReviewStatus.REVIEW
}
