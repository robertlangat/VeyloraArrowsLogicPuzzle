package com.mobitech.arrovexa.ui.achievements

import androidx.annotation.StringRes
import com.mobitech.arrovexa.R

/** Localised title and description resources for each achievement id. */
object AchievementStrings {
    @StringRes
    fun title(id: String): Int = when (id) {
        "first_escape" -> R.string.ach_first_escape_title
        "getting_started" -> R.string.ach_getting_started_title
        "warming_up" -> R.string.ach_warming_up_title
        "half_century" -> R.string.ach_half_century_title
        "arrow_master" -> R.string.ach_arrow_master_title
        "pathfinder" -> R.string.ach_pathfinder_title
        "puzzle_genius" -> R.string.ach_puzzle_genius_title
        "arrovexa_legend" -> R.string.ach_arrovexa_legend_title
        "chapter_one" -> R.string.ach_chapter_one_title
        "bookworm" -> R.string.ach_bookworm_title
        "arrow_sweeper" -> R.string.ach_arrow_sweeper_title
        "arrow_storm" -> R.string.ach_arrow_storm_title
        "perfect_mind" -> R.string.ach_perfect_mind_title
        "flawless" -> R.string.ach_flawless_title
        "no_help_needed" -> R.string.ach_no_help_needed_title
        "star_collector" -> R.string.ach_star_collector_title
        "star_hoarder" -> R.string.ach_star_hoarder_title
        "triple_threat" -> R.string.ach_triple_threat_title
        "comeback" -> R.string.ach_comeback_title
        "silhouette" -> R.string.ach_silhouette_title
        "daily_first" -> R.string.ach_daily_first_title
        "daily_champion" -> R.string.ach_daily_champion_title
        "daily_devotee" -> R.string.ach_daily_devotee_title
        "monthly_champion" -> R.string.ach_monthly_champion_title
        "loyal_player" -> R.string.ach_loyal_player_title
        "expert_initiate" -> R.string.ach_expert_initiate_title
        "expert_elite" -> R.string.ach_expert_elite_title
        "zen_mind" -> R.string.ach_zen_mind_title
        "endless_runner" -> R.string.ach_endless_runner_title
        "endless_legend" -> R.string.ach_endless_legend_title
        "first_theme" -> R.string.ach_first_theme_title
        "collector" -> R.string.ach_collector_title
        "coin_saver" -> R.string.ach_coin_saver_title
        "coin_master" -> R.string.ach_coin_master_title
        else -> R.string.achievements
    }

    @StringRes
    fun description(id: String): Int = when (id) {
        "first_escape" -> R.string.ach_first_escape_desc
        "getting_started" -> R.string.ach_getting_started_desc
        "warming_up" -> R.string.ach_warming_up_desc
        "half_century" -> R.string.ach_half_century_desc
        "arrow_master" -> R.string.ach_arrow_master_desc
        "pathfinder" -> R.string.ach_pathfinder_desc
        "puzzle_genius" -> R.string.ach_puzzle_genius_desc
        "arrovexa_legend" -> R.string.ach_arrovexa_legend_desc
        "chapter_one" -> R.string.ach_chapter_one_desc
        "bookworm" -> R.string.ach_bookworm_desc
        "arrow_sweeper" -> R.string.ach_arrow_sweeper_desc
        "arrow_storm" -> R.string.ach_arrow_storm_desc
        "perfect_mind" -> R.string.ach_perfect_mind_desc
        "flawless" -> R.string.ach_flawless_desc
        "no_help_needed" -> R.string.ach_no_help_needed_desc
        "star_collector" -> R.string.ach_star_collector_desc
        "star_hoarder" -> R.string.ach_star_hoarder_desc
        "triple_threat" -> R.string.ach_triple_threat_desc
        "comeback" -> R.string.ach_comeback_desc
        "silhouette" -> R.string.ach_silhouette_desc
        "daily_first" -> R.string.ach_daily_first_desc
        "daily_champion" -> R.string.ach_daily_champion_desc
        "daily_devotee" -> R.string.ach_daily_devotee_desc
        "monthly_champion" -> R.string.ach_monthly_champion_desc
        "loyal_player" -> R.string.ach_loyal_player_desc
        "expert_initiate" -> R.string.ach_expert_initiate_desc
        "expert_elite" -> R.string.ach_expert_elite_desc
        "zen_mind" -> R.string.ach_zen_mind_desc
        "endless_runner" -> R.string.ach_endless_runner_desc
        "endless_legend" -> R.string.ach_endless_legend_desc
        "first_theme" -> R.string.ach_first_theme_desc
        "collector" -> R.string.ach_collector_desc
        "coin_saver" -> R.string.ach_coin_saver_desc
        "coin_master" -> R.string.ach_coin_master_desc
        else -> R.string.achievements
    }
}
