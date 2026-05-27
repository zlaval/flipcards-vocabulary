package com.ezla.vocabulary.data.entity

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.NordicWalking
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Tour
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "dictionary",
    primaryKeys = ["lexeme_code", "language_code"],
    indices = [
        Index(
            value = ["language_code", "level", "topic", "frequency"],
            name = "index_dictionary_language_code_level_topic_frequency"
        ),
        Index(
            value = ["lexeme_code", "language_code"],
            name = "index_dictionary_lexeme_code_language_code"
        ),
    ],
    foreignKeys = [
        ForeignKey(
            entity = LanguageEntity::class,
            parentColumns = ["code"],
            childColumns = ["language_code"],
            onDelete = ForeignKey.RESTRICT
        ),
    ],
)
data class DictionaryEntity(

    @ColumnInfo(name = "lexeme_code")
    val lexemeCode: String,

    @ColumnInfo(name = "language_code")
    val languageCode: String,

    @ColumnInfo(name = "lexeme")
    val lexeme: String,

    @ColumnInfo(name = "pos")
    val pos: String? = null,

    @ColumnInfo(name = "ipa")
    val ipa: String? = null,

    @ColumnInfo(name = "definition")
    val definition: String? = null,

    @ColumnInfo(name = "level")
    val level: Level,

    @ColumnInfo(name = "topic")
    val topic: Topic,

    @ColumnInfo(name = "frequency")
    val frequency: Int,

    @ColumnInfo(name = "custom_collection_id")
    val customCollectionId: String? = null,

    )

enum class Level {
    A1, A2, B1, B2, C1, C2, CUS
}

enum class Topic(
    val displayName: String,
    val colorLight: String,
    val icon: String
) {
    individual("Individual", "#64B5F6", "ic_person"),
    family("Family", "#F06292", "ic_family"),
    religion("Religion", "#AB47BC", "ic_museum"),
    hobby("Hobby", "#F57F17", "ic_leisure"),
    sport("Sport", "#66BB6A", "ic_movement"),
    relationship("Relationship", "#FF7043", "ic_relationship"),
    virtue("Virtue", "#F57C00", "ic_expression"),
    society("Society", "#81C784", "ic_people"),
    culture("Culture", "#7E57C2", "ic_culture"),
    service("Service", "#26C6DA", "ic_service"),
    communication("Communication", "#1E88E5", "ic_communication"),
    shopping("Shopping", "#FB8C00", "ic_shopping"),
    nature("Nature", "#8BC34A", "ic_environment"),
    food("Food", "#F4511E", "ic_food"),
    finance("Finance", "#66BB6A", "ic_finance"),
    politics("Politics", "#607D8B", "ic_politics"),
    economy("Economy", "#29B6F6", "ic_economy"),
    language("Language", "#8E24AA", "ic_language"),
    expression("Expression", "#E65100", "ic_expression"),
    media("Media", "#00ACC1", "ic_media"),
    health("Health", "#43A047", "ic_health"),
    environment("Environment", "#388E3C", "ic_environment"),
    animal("Animal", "#F57C00", "ic_animals"),
    plant("Plant", "#7CB342", "ic_plants"),
    transport("Transport", "#42A5F5", "ic_transport"),
    technology("Technology", "#5b94b0", "ic_technology"),
    science("Science", "#0288D1", "ic_science"),
    travel("Travel", "#1E88E5", "ic_travel"),
    household("Household", "#AFB42B", "ic_household"),
    home("Home", "#FF7043", "ic_home"),
    holiday("Holiday", "#EF6C00", "ic_holiday"),
    education("Education", "#0288D1", "ic_education"),
    work("Work", "#6D4C41", "ic_work"),
    event("Event", "#8E24AA", "ic_event"),
    generics("Generics", "#9E9E9E", "ic_general"),
    appearance("Appearance", "#78909C", "ic_style"),
    color("Color", "#F9A825", "ic_palette"),
    custom("Custom","#088F8F","ic_custom");


    fun getIcon(): ImageVector {
        return when (icon.lowercase()) {
            "ic_person" -> Icons.Filled.Person
            "ic_relationship" -> Icons.Filled.People
            "ic_family" -> Icons.Filled.FamilyRestroom
            "ic_museum" -> Icons.Filled.AccountBalance
            "ic_leisure" -> Icons.Filled.SportsEsports
            "ic_clothing" -> Icons.Filled.Checkroom
            "ic_movement" -> Icons.Filled.NordicWalking
            "ic_expression" -> Icons.Filled.EmojiEmotions
            "ic_people" -> Icons.Filled.Groups
            "ic_culture" -> Icons.Filled.Museum
            "ic_service" -> Icons.Filled.SupportAgent
            "ic_communication" -> Icons.Filled.ChatBubble
            "ic_shopping" -> Icons.Filled.ShoppingCart
            "ic_environment" -> Icons.Filled.Public
            "ic_food" -> Icons.Filled.RestaurantMenu
            "ic_finance" -> Icons.Filled.AccountBalanceWallet
            "ic_politics" -> Icons.Filled.AccountBalance
            "ic_economy" -> Icons.Filled.AttachMoney
            "ic_language" -> Icons.Filled.Language
            "ic_media" -> Icons.Filled.Movie
            "ic_health" -> Icons.Filled.Favorite
            "ic_animals" -> Icons.Filled.Pets
            "ic_plants" -> Icons.Filled.LocalFlorist
            "ic_transport" -> Icons.Filled.AirportShuttle
            "ic_technology" -> Icons.Filled.Computer
            "ic_science" -> Icons.Filled.Science
            "ic_travel" -> Icons.Filled.Flight
            "ic_household" -> Icons.Filled.Chair
            "ic_home" -> Icons.Filled.Home
            "ic_holiday" -> Icons.Filled.Celebration
            "ic_education" -> Icons.Filled.School
            "ic_work" -> Icons.Filled.Work
            "ic_event" -> Icons.Filled.Event
            "ic_general" -> Icons.Filled.Category
            "ic_style" -> Icons.Filled.Style
            "ic_palette" -> Icons.Filled.Palette
            "ic_custom" -> Icons.Filled.StarRate

            // fallback
            else -> Icons.AutoMirrored.Filled.Help
        }
    }
}

fun DictionaryEntity.toFrequencyTier(): FrequencyTier {
    val score = frequency.coerceAtLeast(0)
    return when (level) {
        Level.A1 -> when {
            score >= 9 -> FrequencyTier.CORE
            score == 8 -> FrequencyTier.COMMON
            else -> FrequencyTier.RARE
        }

        Level.A2 -> when {
            score >= 7 -> FrequencyTier.CORE
            score in 5..6 -> FrequencyTier.COMMON
            else -> FrequencyTier.RARE
        }

        Level.B1 -> when {
            score >= 6 -> FrequencyTier.CORE
            score in 4..5 -> FrequencyTier.COMMON
            else -> FrequencyTier.RARE
        }

        Level.B2 -> when {
            score >= 5 -> FrequencyTier.CORE
            score in 3..4 -> FrequencyTier.COMMON
            else -> FrequencyTier.RARE
        }

        Level.C1, Level.C2 -> when {
            score >= 3 -> FrequencyTier.CORE
            score == 2 -> FrequencyTier.COMMON
            else -> FrequencyTier.RARE
        }

        Level.CUS -> FrequencyTier.ALL
    }
}






