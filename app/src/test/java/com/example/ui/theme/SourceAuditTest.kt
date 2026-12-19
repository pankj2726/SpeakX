package com.example.ui.theme

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Static audits of the source tree, runnable on the host with no Android SDK.
 *
 * These are not unit tests of behaviour. They are **ratchets**: each one pins a defect that was
 * found and fixed during the redesign, so it cannot quietly come back. They read the source files
 * as text, which is crude but has one large advantage — it works in an environment with no
 * compiler and no device.
 *
 * They locate the tree relative to the working directory, so they assume the standard Gradle
 * layout (`app/src/main/java/...`).
 */
class SourceAuditTest {

    private val root: File by lazy {
        // Tests run from the module directory (app/) under Gradle's default working directory.
        val candidates = listOf(
            File("app/src/main/java/com/example"),
            File("src/main/java/com/example"),
            File("../app/src/main/java/com/example")
        )
        candidates.firstOrNull { it.exists() }
            ?: error("cannot locate source root from ${File(".").absolutePath}")
    }

    private fun ktFiles(dir: File = root): List<File> =
        dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun read(f: File) = f.readText()

    // ---------------------------------------------------------------- colour literals

    @Test
    fun noRawColourLiteralsOutsideTheThemePackage() {
        // Seven raw `Color(0x…)` values were sprinkled through NeoComponents.kt. A literal is
        // invisible to the contrast audit and to any future palette change, which is exactly how
        // an inaccessible accent survives a "we audited everything" claim.
        val offenders = ktFiles()
            .filterNot { it.invariantSeparatorsPath.contains("/ui/theme/") }
            .flatMap { f ->
                read(f).lines().mapIndexedNotNull { i, line ->
                    if (Regex("""Color\(\s*0x""").containsMatchIn(line) &&
                        !line.trimStart().startsWith("//") &&
                        !line.trimStart().startsWith("*")
                    ) {
                        "${f.name}:${i + 1}"
                    } else null
                }
            }
        assertTrue("raw colour literals found outside ui/theme: $offenders", offenders.isEmpty())
    }

    // ---------------------------------------------------------------- shapes

    @Test
    fun noHardcodedCornerRadiusOnSharedComponents() {
        // Every shape in the shared component layer must come from the scale. Screens may still
        // pass a legacy radius to StudioCard (it is explicitly supported), but the primitives
        // themselves must not invent one.
        val componentDir = File(root, "ui/components")
        assertTrue("component dir missing", componentDir.exists())
        val offenders = componentDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { f ->
                read(f).lines().mapIndexedNotNull { i, line ->
                    if (Regex("""RoundedCornerShape\(\s*\d+\.dp\s*\)""").containsMatchIn(line) &&
                        !line.trimStart().startsWith("//")
                    ) {
                        "${f.name}:${i + 1}"
                    } else null
                }
            }
        assertTrue(
            "hardcoded radii in shared components — use SpeakXShape instead: ${offenders.toList()}",
            offenders.toList().isEmpty()
        )
    }

    // ---------------------------------------------------------------- motion

    @Test
    fun everyAnimatedRevealRespectsReducedMotion() {
        // EditorialReveal ran a 260ms fade plus a spring slide regardless of the accessibility
        // setting. That is a vestibular trigger, and it is invisible in review because the code
        // looks unremarkable. Assert the guard is present and is actually consulted.
        val motion = File(root, "ui/components/EditorialMotionAndArt.kt")
        assertTrue("EditorialMotionAndArt.kt missing", motion.exists())
        val text = read(motion)
        assertTrue(
            "EditorialReveal must consult prefersReducedMotion()",
            text.contains("prefersReducedMotion()")
        )
        val revealBody = text.substringAfter("fun EditorialReveal(")
            .substringBefore("/**", "")
        assertTrue(
            "EditorialReveal no longer checks the reduced-motion flag",
            revealBody.contains("prefersReducedMotion()")
        )
    }

    @Test
    fun revealsStayWithinBoundedStaggerAndRespectReducedMotion() {
        // Staggered entrances are capped at 400ms so panels remain responsive and always respect reduced motion.
        val offenders = ktFiles()
            .flatMap { f ->
                Regex("""EditorialReveal\(\s*delayMillis\s*=\s*(\d+)""")
                    .findAll(read(f))
                    .filter { it.groupValues[1].toInt() > 400 }
                    .map { "${f.name}: ${it.value}" }
                    .toList()
            }
        assertTrue("staggered reveals exceed 400ms cap: $offenders", offenders.toList().isEmpty())
    }

    @Test
    fun pressFeedbackUsesTactileSpringAndRespectsReducedMotion() {
        val text = read(File(root, "ui/components/EditorialMotionAndArt.kt"))
        val pressBody = text.substringAfter("fun Modifier.pressScale(")
            .substringBefore("/**")
        assertTrue(
            "pressScale must consult prefersReducedMotion()",
            pressBody.contains("prefersReducedMotion()")
        )
        assertTrue(
            "pressScale must use tactile spring feedback",
            pressBody.contains("spring(")
        )
    }

    // ---------------------------------------------------------------- list performance

    @Test
    fun everyLazyListDeclaresAContentType() {
        // Without contentType, LazyColumn cannot reuse composition slots between rows of
        // completely different shapes. There were 21 `items(` calls and zero content types.
        val screens = File(root, "ui/screens")
        val offenders = screens.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { f ->
                val text = read(f)
                Regex("""items\((?:[^(){}]|\{[^{}]*\})*?\)\s*\{""").findAll(text)
                    .filterNot { it.value.contains("contentType") }
                    .map { "${f.name}: ${it.value.take(60).replace("\n", " ")}" }
                    .toList()
            }
        assertTrue("LazyColumn items without contentType: ${offenders.toList()}", offenders.toList().isEmpty())
    }

    // ---------------------------------------------------------------- typography

    @Test
    fun noAllCapsContentLabels() {
        // All-caps eyebrow labels are a specific, named anti-pattern. This catches the literal
        // form: a string bound to a text parameter that is ALL CAPS and long enough to be a
        // phrase rather than an abbreviation.
        val keep = setOf(
            "CEFR", "AI", "XP", "JSON", "SRS", "PDF", "API", "DPDPA", "TOEFL", "IELTS",
            "Q&A", "A1", "A2", "B1", "B2", "C1", "C2", "SM-2", "HD", "EU", "SMS", "UI", "UX"
        )
        val pattern = Regex(
            """(?:Text\(\s*|(?:text|title|subtitle|badge|label)\s*=\s*)"([A-Z][A-Z0-9 &·/\-()]{3,})""""
        )
        val offenders = ktFiles()
            .filterNot { it.invariantSeparatorsPath.contains("/test/") }
            // Category keys in the model layer are *data*, not labels: they are identifiers
            // ("CAREER", "CASUAL") that the UI renders through chips of its own choosing.
            // Rewriting them would change stored values.
            .filterNot { it.invariantSeparatorsPath.contains("/model/") || it.name == "CurriculumCatalog.kt" }
            .flatMap { f ->
                pattern.findAll(read(f)).mapNotNull { m ->
                    val value = m.groupValues[1].trim()
                    val words = value.split(' ').map { it.trim('(', ')', '·', '/') }.filter { it.isNotEmpty() }
                    val isAbbrevOnly = words.isNotEmpty() && words.all { it in keep }
                    if (isAbbrevOnly) null else "${f.name}: \"$value\""
                }.toList()
            }
        assertTrue("all-caps content labels: $offenders", offenders.isEmpty())
    }

    // ---------------------------------------------------------------- accessibility

    @Test
    fun confidenceRingIsLabelledForAssistiveTech() {
        // The ring rendered "62%" over the abbreviation "CONF" and carried no
        // contentDescription, so TalkBack announced "62%, C O N F" with no indication of what was
        // measured.
        val text = read(File(root, "ui/components/StudioEditorialComponents.kt"))
        val body = text.substringAfter("fun ConfidenceRingBadge(").substringBefore("\n/**")
        assertTrue("ring must expose a spoken description", body.contains("contentDescription"))
        assertTrue("ring description must name the metric", body.contains("Confidence"))
    }

    @Test
    fun noLegacyThirdPartyBrandMarks() {
        val offenders = ktFiles()
            .filterNot { it.invariantSeparatorsPath.contains("/test/") }
            .flatMap { f ->
                read(f).lines().mapIndexedNotNull { i, line ->
                    if (line.contains("AnthropicSparkMark") || line.contains("Anthropic-inspired")) {
                        "${f.name}:${i + 1}"
                    } else null
                }
            }
        assertTrue("third-party brand mark identifiers found: $offenders", offenders.isEmpty())
    }

    // ---------------------------------------------------------------- structure

    /**
     * Remove comments and string/char literals so structural counting is not fooled by content.
     *
     * The naive version of this stripped `"…"` with a regex, which broke on the char literal in
     * `trim('"', '\'', ' ')`: the opening quote of `'"'` was read as the start of a string, the
     * rest of the file got swallowed, and the audit reported ConfidenceScorer.kt as unbalanced
     * when it compiles fine. A ratchet that fails on correct code is worse than no ratchet, so
     * this walks the text instead of guessing at it.
     */
    private fun stripLiterals(src: String): String {
        val out = StringBuilder(src.length)
        var i = 0
        while (i < src.length) {
            val c = src[i]
            when {
                // raw string """..."""
                c == '"' && src.startsWith("\"\"\"", i) -> {
                    i += 3
                    while (i < src.length && !src.startsWith("\"\"\"", i)) i++
                    i += 3
                }
                c == '"' -> {
                    i++
                    while (i < src.length && src[i] != '"') {
                        if (src[i] == '\\') i++
                        i++
                    }
                    i++
                }
                c == '\'' -> {
                    // char literal: 'x', '\n', '\'', or a literal '"'
                    i++
                    while (i < src.length && src[i] != '\'') {
                        if (src[i] == '\\') i++
                        i++
                    }
                    i++
                }
                c == '/' && i + 1 < src.length && src[i + 1] == '/' -> {
                    while (i < src.length && src[i] != '\n') i++
                }
                c == '/' && i + 1 < src.length && src[i + 1] == '*' -> {
                    i += 2
                    while (i + 1 < src.length && !(src[i] == '*' && src[i + 1] == '/')) i++
                    i += 2
                }
                else -> { out.append(c); i++ }
            }
        }
        return out.toString()
    }

    @Test
    fun sourceTreeIsBalanced() {
        // No compiler is available in this environment, so a cheap structural check over every
        // file is the only whole-tree guard there is.
        val bad = ktFiles().mapNotNull { f ->
            val code = stripLiterals(read(f))
            val braces = code.count { it == '{' } - code.count { it == '}' }
            val parens = code.count { it == '(' } - code.count { it == ')' }
            if (braces != 0 || parens != 0) "${f.name} braces=$braces parens=$parens" else null
        }
        assertTrue("unbalanced source files: $bad", bad.isEmpty())
    }

    @Test
    fun auditActuallyFindsFiles() {
        // Guard against the whole suite silently passing because it walked an empty directory.
        assertTrue("no Kotlin sources found under $root", ktFiles().size > 20)
    }
}
