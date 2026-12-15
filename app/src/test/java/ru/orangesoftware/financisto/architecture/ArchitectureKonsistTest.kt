// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.orangesoftware.financisto.utils.PersistableEnum
import java.io.File

class ArchitectureKonsistTest {

    private val productionScope = Konsist.scopeFromProduction()
    private val testScope = Konsist.scopeFromTest()

    private fun concreteViewModels(): List<KoClassDeclaration> {
        val viewModels = productionScope
            .classes()
            .filter { cls ->
                !cls.hasAbstractModifier && cls.parents().any { it.name == "ViewModel" }
            }
        assertTrue(
            "Expected at least one concrete ViewModel in production scope",
            viewModels.isNotEmpty(),
        )
        return viewModels
    }

    @Test
    fun everyConcreteViewModelIsRegisteredInKoin() {
        val viewModels = concreteViewModels()
        val koinModuleFiles = productionScope.files.filter { file ->
            file.imports.any { it.name == "org.koin.dsl.module" } &&
                MODULE_DECL_REGEX.containsMatchIn(file.text)
        }
        assertTrue("Expected Koin module files in production scope", koinModuleFiles.isNotEmpty())

        val combinedKoinText = koinModuleFiles.joinToString("\n") { it.text }
        val unregistered = viewModels.filterNot { vm ->
            Regex("\\b${Regex.escape(vm.name)}\\b").containsMatchIn(combinedKoinText)
        }

        assertTrue(
            "Concrete ViewModels missing Koin registration: ${unregistered.map { it.name }}",
            unregistered.isEmpty(),
        )
    }

    @Test
    fun everyFeatureKoinModuleIsIncludedInAppModules() {
        val koinModuleProps = productionScope
            .properties()
            .filter { prop ->
                prop.isTopLevel && MODULE_DECL_REGEX.containsMatchIn(prop.text)
            }
        assertTrue("Expected top-level Koin module properties", koinModuleProps.isNotEmpty())

        val javaAppKoinFile = productionScope.files.firstOrNull { file ->
            file.name == "JavaAppKoin"
        } ?: error("JavaAppKoin.kt not found in production scope")

        val modulesProp = javaAppKoinFile.properties().firstOrNull { it.name == "modules" }
            ?: error("Top-level `modules` list not found in JavaAppKoin.kt")

        val includedModuleRefs = buildSet {
            addAll(Regex("\\b([A-Za-z0-9_]+)\\b").findAll(modulesProp.text).map { it.groupValues[1] })
            koinModuleProps.forEach { prop ->
                INCLUDES_REGEX.findAll(prop.text).forEach { match ->
                    match.groupValues[1].split(',').forEach { arg ->
                        val trimmed = arg.trim()
                        if (trimmed.isNotEmpty()) add(trimmed)
                    }
                }
            }
        }

        val unlinked = koinModuleProps.filterNot { prop -> prop.name in includedModuleRefs }
        assertTrue(
            "Koin module definitions not included in JavaAppKoin.modules: ${unlinked.map { it.name }}",
            unlinked.isEmpty(),
        )
    }

    @Test
    fun modernViewModelsUseAppStateAndNotStateFlow() {
        val viewModels = concreteViewModels()
        val vmNames = viewModels.map { it.name }.toSet()
        val staleAllowlist = LEGACY_STATEFLOW_VM_ALLOWLIST - vmNames
        assertTrue(
            "Stale entries in LEGACY_STATEFLOW_VM_ALLOWLIST: $staleAllowlist",
            staleAllowlist.isEmpty(),
        )

        val modernViewModels = viewModels.filterNot { it.name in LEGACY_STATEFLOW_VM_ALLOWLIST }
        assertTrue("Expected modern AppState ViewModels", modernViewModels.isNotEmpty())

        val violations = mutableListOf<String>()
        modernViewModels.forEach { vm ->
            val imports = vm.containingFile.imports.map { it.name }.toSet()
            if ("androidx.appstate.transform.transform" !in imports) {
                violations.add("${vm.name}: missing androidx.appstate.transform.transform import")
            }
            val stateFlowImport = "kotlinx.coroutines.flow.StateFlow" in imports ||
                "kotlinx.coroutines.flow.MutableStateFlow" in imports
            if (stateFlowImport) {
                violations.add("${vm.name}: imports StateFlow/MutableStateFlow (use Jetpack AppState)")
            }
            val stateFlowProps = vm.properties(includeNested = true).filter { prop ->
                val typeText = prop.type?.text.orEmpty()
                typeText.contains("StateFlow")
            }
            if (stateFlowProps.isNotEmpty()) {
                violations.add("${vm.name}: declares StateFlow property ${stateFlowProps.map { it.name }}")
            }
        }

        assertTrue(
            "Modern ViewModel AppState violations:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun viewModelsAndRepositoriesDoNotHoldUiTypes() {
        val targets = productionScope
            .classes()
            .filter { cls ->
                cls.parents().any { it.name == "ViewModel" } || cls.name.endsWith("Repository")
            }
        assertTrue("Expected ViewModel or Repository classes in production scope", targets.isNotEmpty())

        val violations = mutableListOf<String>()
        targets.forEach { cls ->
            val constructorTypes = cls.constructors.flatMap { it.parameters }.map { p ->
                "${p.name}: ${p.type.text}"
            }
            val propertyTypes = cls.properties(includeNested = true).mapNotNull { prop ->
                prop.type?.let { "${prop.name}: ${it.text}" }
            }
            val functionParamTypes = cls.functions(includeNested = true)
                .flatMap { fn -> fn.parameters.map { p -> "${fn.name}(${p.name}: ${p.type.text})" } }

            (constructorTypes + propertyTypes + functionParamTypes).forEach { signature ->
                val matchedUiType = FORBIDDEN_UI_TYPES.firstOrNull { uiType ->
                    Regex("\\b${Regex.escape(uiType)}\\b").containsMatchIn(signature)
                }
                if (matchedUiType != null) {
                    violations.add("${cls.name} holds UI type '$matchedUiType' in `$signature`")
                }
            }
        }

        assertTrue(
            "ViewModels and Repositories must not hold Activity/View/Dialog types:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun everyConcreteViewModelHasMatchingUnitTest() {
        val viewModels = concreteViewModels()
        val testClassNames = testScope.classes().map { it.name }.toSet()
        assertTrue("Expected test classes in test scope", testClassNames.isNotEmpty())

        val untested = viewModels.filterNot { vm ->
            testClassNames.any { testName -> testName.startsWith(vm.name) && testName.endsWith("Test") }
        }

        assertTrue(
            "Concrete ViewModels missing a matching *Test class: ${untested.map { it.name }}",
            untested.isEmpty(),
        )
    }

    @Test
    fun allPersistedEnumsImplementPersistableEnumWithDisjointCodes() {
        val violations = mutableListOf<String>()
        PERSISTED_ENUM_CLASS_NAMES.forEach { fqcn ->
            collectPersistableEnumViolations(fqcn, violations)
        }
        assertTrue(
            "Persisted enum contract violations:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun productionCodeDoesNotUseValueOfOnPersistableEnums() {
        val repoRoot = resolveRepoRoot()
        val sourceDirs = PRODUCTION_SOURCE_DIRS.map { relPath ->
            File(repoRoot, relPath).also { dir ->
                assertTrue("Expected production source directory to exist: $relPath", dir.isDirectory)
            }
        }
        val productionFiles = sourceDirs.flatMap { dir ->
            dir.walkTopDown().filter { file ->
                file.isFile && (file.extension == "kt" || file.extension == "java")
            }.toList()
        }
        assertTrue("Expected production Kotlin/Java files", productionFiles.isNotEmpty())

        val violations = mutableListOf<String>()
        productionFiles.forEach { file ->
            val relPath = file.relativeTo(repoRoot).invariantSeparatorsPath
            scanProductionFileForForbiddenEnumCalls(file, relPath, violations)
        }
        assertTrue(
            "Forbidden enum .valueOf/.name usage in production code:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    private fun collectPersistableEnumViolations(
        fqcn: String,
        violations: MutableList<String>,
    ) {
        val enumClass = Class.forName(fqcn)
        val constants = enumClass.enumConstants.orEmpty()
        when {
            !enumClass.isEnum -> violations.add("$fqcn is not an enum class")
            !PersistableEnum::class.java.isAssignableFrom(enumClass) ->
                violations.add("$fqcn does not implement PersistableEnum")
            constants.isEmpty() -> violations.add("$fqcn has no enum constants")
            else -> validateEnumConstants(enumClass.simpleName, constants, violations)
        }
    }

    private fun validateEnumConstants(
        enumSimpleName: String,
        constants: Array<out Any>,
        violations: MutableList<String>,
    ) {
        val seenCodes = mutableMapOf<String, String>()
        constants.forEach { rawConstant ->
            val enumConstant = rawConstant as Enum<*>
            val persistable = rawConstant as PersistableEnum
            val label = "$enumSimpleName.${enumConstant.name}"
            recordCode(persistable.dbCode, "$label.dbCode", seenCodes, violations)
            persistable.legacyCodes.forEach { legacyCode ->
                recordCode(legacyCode, "$label.legacyCodes", seenCodes, violations)
            }
        }
    }

    private fun recordCode(
        code: String,
        owner: String,
        seenCodes: MutableMap<String, String>,
        violations: MutableList<String>,
    ) {
        if (code.isBlank()) {
            violations.add("$owner has a blank persisted code")
            return
        }
        val previousOwner = seenCodes.put(code, owner)
        if (previousOwner != null) {
            violations.add("Duplicate persisted code '$code' between $previousOwner and $owner")
        }
    }

    private fun scanProductionFileForForbiddenEnumCalls(
        file: File,
        relPath: String,
        violations: MutableList<String>,
    ) {
        val text = file.readText()
        if ("PersistableEnum" in text) {
            checkPersistableEnumDbCodeDefinition(text, relPath, violations)
        }
        text.lines().forEachIndexed { index, line ->
            val lineNumber = index + 1
            if (ENUM_VALUE_OF_REGEX.containsMatchIn(line)) {
                violations.add("$relPath:$lineNumber: uses Enum.valueOf(")
            }
            PERSISTED_ENUM_VALUE_OF_REGEX.find(line)?.let { match ->
                violations.add("$relPath:$lineNumber: uses ${match.value.trim()}")
            }
            PERSISTED_ENUM_CONSTANT_NAME_REGEX.find(line)?.let { match ->
                violations.add("$relPath:$lineNumber: uses ${match.value.trim()} instead of dbCode")
            }
            if (file.name == "FieldType.java" && FIELD_TYPE_NAME_REGEX.containsMatchIn(line)) {
                violations.add("$relPath:$lineNumber: uses .name on enum in FieldType")
            }
            if (file.name == "DatabaseMappers.kt" && hasDatabaseMappersEnumNameCall(line)) {
                violations.add("$relPath:$lineNumber: uses .name/.name() on PersistableEnum in DatabaseMappers")
            }
        }
    }

    private fun checkPersistableEnumDbCodeDefinition(
        text: String,
        relPath: String,
        violations: MutableList<String>,
    ) {
        GET_DB_CODE_RETURNS_NAME_REGEX.findAll(text).forEach { match ->
            val lineNumber = text.substring(0, match.range.first).count { it == '\n' } + 1
            violations.add("$relPath:$lineNumber: getDbCode() must return an explicit literal, not name()")
        }
        KOTLIN_DB_CODE_USES_NAME_REGEX.findAll(text).forEach { match ->
            val lineNumber = text.substring(0, match.range.first).count { it == '\n' } + 1
            violations.add("$relPath:$lineNumber: dbCode must use an explicit literal, not name")
        }
    }

    private fun hasDatabaseMappersEnumNameCall(line: String): Boolean =
        ENUM_NAME_PAREN_REGEX.containsMatchIn(line) ||
            DATABASE_MAPPERS_PERSISTED_ENUM_NAME_REGEX.containsMatchIn(line)

    private fun resolveRepoRoot(): File {
        var dir: File? = File(".").canonicalFile
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").isFile) {
                return dir
            }
            dir = dir.parentFile
        }
        error("Could not locate repository root containing settings.gradle.kts")
    }

    private companion object {
        val MODULE_DECL_REGEX = Regex("""=\s*module\s*\{""")
        val INCLUDES_REGEX = Regex("""\bincludes\s*\(([^)]*)\)""")
        val LEGACY_STATEFLOW_VM_ALLOWLIST = setOf(
            "MonthlyViewViewModel",
            "PlannerViewModel",
        )
        val FORBIDDEN_UI_TYPES = setOf(
            "Activity",
            "FragmentActivity",
            "ComponentActivity",
            "AppCompatActivity",
            "View",
            "TextView",
            "ListView",
            "Dialog",
            "AlertDialog",
            "ProgressDialog",
        )
        val PERSISTED_ENUM_CLASS_NAMES = listOf(
            "ru.orangesoftware.financisto.model.TransactionStatus",
            "ru.orangesoftware.financisto.model.SymbolFormat",
            "ru.orangesoftware.financisto.model.AccountType",
            "ru.orangesoftware.financisto.model.CardIssuer",
            "ru.orangesoftware.financisto.model.ElectronicPaymentType",
            "ru.orangesoftware.financisto.recur.RecurrenceFrequency",
            "ru.orangesoftware.financisto.recur.RecurrenceUntil",
            "ru.orangesoftware.financisto.recur.RecurrenceViewFactory\$DayOfWeek",
            "ru.orangesoftware.financisto.recur.RecurrenceViewFactory\$MonthlyPattern",
            "ru.orangesoftware.financisto.recur.RecurrenceViewFactory\$SpecificDayPrefix",
            "ru.orangesoftware.financisto.recur.RecurrenceViewFactory\$SpecificDayPostfix",
            "ru.orangesoftware.financisto.recur.NotificationOptions\$VibrationPattern",
            "ru.orangesoftware.financisto.recur.NotificationOptions\$LedColor",
            "ru.orangesoftware.financisto.utils.RecurUtils\$RecurInterval",
            "ru.orangesoftware.financisto.utils.RecurUtils\$RecurPeriod",
            "ru.orangesoftware.financisto.utils.RecurUtils\$DayOfWeek",
            "ru.orangesoftware.financisto.utils.MyPreferences\$AccountSortOrder",
            "ru.orangesoftware.financisto.utils.MyPreferences\$LocationsSortOrder",
            "ru.orangesoftware.financisto.utils.MyPreferences\$TemplatesSortOrder",
            "ru.orangesoftware.financisto.utils.MyPreferences\$BudgetsSortOrder",
            "ru.orangesoftware.financisto.utils.MyPreferences\$StartupScreen",
            "ru.orangesoftware.financisto.rates.ExchangeRateProviderFactory",
            "ru.orangesoftware.financisto.filter.WhereFilter\$Operation",
            "ru.orangesoftware.financisto.datetime.PeriodType",
            "ru.orangesoftware.financisto.report.ReportType",
            "ru.orangesoftware.financisto.report.IncomeExpense",
        )
        val PERSISTED_ENUM_SIMPLE_NAMES = listOf(
            "TransactionStatus",
            "SymbolFormat",
            "AccountType",
            "CardIssuer",
            "ElectronicPaymentType",
            "RecurrenceFrequency",
            "RecurrenceUntil",
            "DayOfWeek",
            "MonthlyPattern",
            "SpecificDayPrefix",
            "SpecificDayPostfix",
            "VibrationPattern",
            "LedColor",
            "RecurInterval",
            "RecurPeriod",
            "AccountSortOrder",
            "LocationsSortOrder",
            "TemplatesSortOrder",
            "BudgetsSortOrder",
            "StartupScreen",
            "ExchangeRateProviderFactory",
            "Operation",
            "PeriodType",
            "ReportType",
            "IncomeExpense",
        )
        val PRODUCTION_SOURCE_DIRS = listOf(
            "app/src/main/java",
            "transaction/src/main/java",
            "appfunctions/src/main/java",
            "core/designsystem/src/main/java",
        )
        val ENUM_VALUE_OF_REGEX = Regex("""\bEnum\s*\.\s*valueOf\s*\(""")
        val PERSISTED_ENUM_VALUE_OF_REGEX = Regex(
            """\b(?:${PERSISTED_ENUM_SIMPLE_NAMES.joinToString("|")})\s*\.\s*valueOf\s*\(""",
        )
        val PERSISTED_ENUM_CONSTANT_NAME_REGEX = Regex(
            """\b(?:${PERSISTED_ENUM_SIMPLE_NAMES.joinToString("|")})""" +
                """\s*\.\s*[A-Za-z0-9_]+\s*\.\s*name\b(?:\s*\(\s*\))?""",
        )
        val GET_DB_CODE_RETURNS_NAME_REGEX = Regex(
            """\bgetDbCode\s*\(\s*\)\s*\{[^}]*\b(?:this\.)?name\s*\(\s*\)""",
            RegexOption.DOT_MATCHES_ALL,
        )
        val KOTLIN_DB_CODE_USES_NAME_REGEX = Regex(
            """\bdbCode\b\s*(?::\s*String\s*)?(?:=\s*(?:this\.)?name\b|""" +
                """get\s*\(\s*\)\s*(?:=\s*(?:this\.)?name\b|\{[^}]*\breturn\s+(?:this\.)?name\b))""",
            RegexOption.DOT_MATCHES_ALL,
        )
        val FIELD_TYPE_NAME_REGEX = Regex("""\.name\b""")
        val ENUM_NAME_PAREN_REGEX = Regex("""\.name\s*\(""")
        val DATABASE_MAPPERS_PERSISTED_ENUM_NAME_REGEX = Regex(
            """\b(?:symbolFormat|status|accountType|cardIssuer|electronicPaymentType|""" +
                """${PERSISTED_ENUM_SIMPLE_NAMES.joinToString("|")})\b[^\n;]*?\.\s*name\b""",
        )
    }
}
