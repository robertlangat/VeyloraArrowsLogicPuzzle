package com.mobitech.arrovexa.game.levels

import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.Puzzle

/** Hand-designed introductory levels that teach the rules one idea at a time. */
object HandcraftedLevels {

    /** The interactive onboarding board: one arrow must leave before another can. */
    val tutorial: Puzzle by lazy {
        AsciiLevel.parse(
            "tutorial", Difficulty.BEGINNER,
            listOf(
                "aaA.",
                ".B..",
                ".bcC",
            ),
        )
    }

    private val designs: List<List<String>> = listOf(
        // 1 - every arrow is free: learn to tap
        listOf(
            "aaA.",
            "....",
            "Bb..",
            "..cC",
        ),
        // 2 - first blocked arrows
        listOf(
            "aaaA.",
            "....D",
            ".B..d",
            ".bcCd",
        ),
        // 3 - clear the edge to open the row
        listOf(
            ".aaA.",
            "B....",
            "b.cC.",
            "b...d",
            "eeE.D",
        ),
        // 4 - bent arrows
        listOf(
            "aA.bB",
            "a..b.",
            "cccC.",
            "fF..d",
            "Ee..d",
            "....D",
        ),
        // 5 - a chain of three
        listOf(
            ".aaaaA",
            "B....C",
            "b.dD.c",
            "b....c",
            "eeeE.c",
            "Ff.gG.",
        ),
        // 6 - the U-turn
        listOf(
            "aaAbB.",
            ".u.U..",
            ".u.u.c",
            ".uuu.c",
            "D....C",
            "deeeE.",
        ),
        // 7 - zigzags
        listOf(
            "A...C.",
            "a.bBc.",
            "a...cc",
            "dD.e.c",
            "...e..",
            "fF.E..",
            "...ggG",
        ),
        // 8 - plan ahead
        listOf(
            "aaaaaA.",
            "B.....c",
            "b.dddDc",
            "b.e...c",
            "b.E...C",
            "hH.....",
            "ffF.gG.",
        ),
    )

    val count: Int get() = designs.size

    fun level(number: Int): Puzzle {
        require(number in 1..designs.size)
        return AsciiLevel.parse("classic:$number", Difficulty.BEGINNER, designs[number - 1])
    }
}
