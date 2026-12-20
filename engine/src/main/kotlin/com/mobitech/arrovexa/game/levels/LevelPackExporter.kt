package com.mobitech.arrovexa.game.levels

import com.mobitech.arrovexa.game.generator.PuzzleGenerator
import com.mobitech.arrovexa.game.solver.PuzzleSolver
import java.io.File

/**
 * Build-time tool: generates, validates and writes the shipped classic level pack.
 * Run with `./gradlew :engine:exportLevels`. Any invalid or duplicate level aborts the export.
 */
object LevelPackExporter {
    fun build(count: Int = LevelCatalog.INITIAL_LEVELS): List<String> {
        val generator = PuzzleGenerator()
        val seen = HashSet<String>()
        val lines = ArrayList<String>(count)
        for (level in 1..count) {
            var variant = 0
            while (true) {
                val p = LevelCatalog.generate(level, generator, variant)
                val report = PuzzleSolver.validate(p)
                check(report.valid) { "Level $level failed validation: $report" }
                if (seen.add(p.fingerprint)) {
                    lines += LevelCodec.encode(p)
                    break
                }
                variant++
                check(variant < 20) { "Level $level keeps duplicating an earlier layout" }
            }
        }
        return lines
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val out = File(args.firstOrNull() ?: "app/src/main/assets/levels/classic_v1.txt")
        val lines = build()
        out.parentFile?.mkdirs()
        out.writeText(
            "# Arrovexa classic levels, generator v${LevelCatalog.GENERATOR_VERSION}. " +
                "Generated and solver-validated by LevelPackExporter; do not edit by hand.\n" +
                lines.joinToString("\n") + "\n",
        )
        println("Wrote ${lines.size} validated levels to ${out.path}")
    }
}
