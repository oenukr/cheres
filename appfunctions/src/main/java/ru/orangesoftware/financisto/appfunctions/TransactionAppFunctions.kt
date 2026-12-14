// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.appfunctions

import android.app.PendingIntent
import android.net.Uri
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionBehaviorHints
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.round
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@RequiresApi(value = 36)
@AppFunctionServiceEntryPoint(
    serviceName = "TransactionAppFunctionService",
    appFunctionXmlFileName = "financisto_app_function_service",
)
abstract class TransactionAppFunctions : AppFunctionService(), KoinComponent {

    private val db: AppFunctionDatabase by inject()
    private val clock: Clock by lazy { getKoin().getOrNull<Clock>() ?: Clock.System }

    /**
     * Classifies every receipt entry against existing categories and resolves candidate accounts.
     *
     * For itemized receipts, always pass every purchased entry in [lineItems]. Each entry is classified
     * independently without falling back to a single retailer, payee, or account category. Matched entries
     * are gathered by category in [ReceiptTransactionPreparation.suggestedSplits], and unmatched entries are
     * preserved individually with a null category so you can map them semantically against
     * [ReceiptTransactionPreparation.candidateCategories]. Only when every entry matches the same single
     * category is [ReceiptTransactionPreparation.suggestedCategory] set for a single-category transaction;
     * when entries match two or more distinct categories, [ReceiptTransactionPreparation.isSplitTransaction]
     * is true. If [receiptDateTime] is null and [receiptImageUri] is provided, extracts the date and time
     * from the image EXIF metadata when available.
     *
     * @param merchantName Merchant or payee name extracted from the receipt (e.g. "Whole Foods").
     * @param receiptItems Summary of purchased items used only when [lineItems] is empty.
     * @param lineItems All individual receipt entries used to classify, group, and detect split categories.
     * @param accountQuery Optional account name hint to match against active accounts (e.g. "Cash", "Main Card").
     * @param categoryQuery Optional category name hint in the user's category language (e.g. "Groceries", "Продукти").
     * Ignored when [lineItems] is non-empty. Categories may be user-defined in any language; map every
     * receipt item semantically to [ReceiptTransactionPreparation.candidateCategories].
     * @param receiptDateTime Date and time extracted from the receipt, if available.
     * @param receiptImageUri URI of the receipt photo used for EXIF date fallback when [receiptDateTime] is null.
     * @param isIncome True for an income receipt, false or null for an expense receipt.
     * @return A [ReceiptTransactionPreparation] with candidate accounts, suggested category or splits, and flags.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    @AppFunctionBehaviorHints(
        isReadOnly = true,
        isDestructive = false,
        isIdempotent = true,
        isOpenWorld = false,
    )
    suspend fun prepareReceiptTransaction(
        merchantName: String? = null,
        receiptItems: String? = null,
        lineItems: List<ReceiptLineItem> = emptyList(),
        accountQuery: String? = null,
        categoryQuery: String? = null,
        receiptDateTime: LocalDateTime? = null,
        receiptImageUri: Uri? = null,
        isIncome: Boolean? = null,
    ): ReceiptTransactionPreparation = executeOnIo("Failed to prepare receipt transaction.") {
        lineItems.forEachIndexed { index, item ->
            item.amount?.let { toValidatedMinorUnits(it, "Line item #${index + 1} amount", allowNegative = false) }
        }
        val accounts = db.getAccounts()
        val catalog = ClassificationCatalog(db.getCategories(), db.getPayees(), db.getCategoryHistory())
        val matchedAccount = resolveCandidateAccount(accounts, accountQuery)
        val matchedPayee =
            merchantName?.let { CategoryClassifier.findBestMatch(catalog.payees, it) { p -> p.title } }
        val resolvedPayeeName = matchedPayee?.title ?: merchantName?.trim()?.takeIf { it.isNotEmpty() }
        val resolvedDateTime = receiptDateTime ?: receiptImageUri?.let(db::extractReceiptImageDateTime)
        val isIncomeTransaction = isIncome == true
        val candidateCategories = catalog.categories
            .filter { it.isIncome == isIncomeTransaction }
            .ifEmpty { catalog.categories }
            .map { CategoryOption(it.id, it.title, it.fullPath, it.isIncome) }
        val resolution = resolveReceiptCategories(
            catalog = catalog,
            lineItems = lineItems,
            categoryQuery = categoryQuery,
            merchantName = merchantName,
            receiptItems = receiptItems,
            matchedAccount = matchedAccount,
            isIncome = isIncomeTransaction,
        )
        ReceiptTransactionPreparation(
            matchedAccount = matchedAccount?.let { AccountOption(it.id, it.title, it.currencyCode, it.type) },
            candidateAccounts = accounts.map { AccountOption(it.id, it.title, it.currencyCode, it.type) },
            suggestedCategory = resolution.suggestedCategory,
            categoryConfidence = resolution.confidence.name,
            isSplitTransaction = resolution.isSplit,
            suggestedSplits = resolution.suggestedSplits,
            candidateCategories = candidateCategories,
            resolvedPayeeName = resolvedPayeeName,
            resolvedDateTime = resolvedDateTime,
            requiresAccountSelection = matchedAccount == null,
            requiresCategoryConfirmation = resolution.isSplit ||
                resolution.confidence.ordinal <= CategoryMatchConfidence.LOW.ordinal,
        )
    }

    /**
     * Prepares an expense, income, split transaction, or transfer draft and returns a PendingIntent to review it.
     *
     * Resolves accounts, categories or splits, payee, date, and optional receipt attachment without writing
     * to the Financisto database yet. If [toAccountName] or [toAccountId] is provided, prepares a transfer
     * from the source account to that destination account. If [splits] is non-empty, resolves each entry's
     * category, gathers entries sharing the same category by summing amounts, and creates a split transaction
     * when two or more distinct categories remain; if all entries resolve to a single category, collapses the
     * draft into a single-category expense or income. Otherwise, prepares a single-category expense or income.
     *
     * @param amount Non-zero transaction amount with at most 2 decimal places (e.g. 15.50).
     * @param accountName Optional name of an existing active source account (e.g. "Cash"). Used when [accountId]
     * is null.
     * @param categoryName Optional name or full path of an existing category (e.g. "Food > Groceries",
     * "Їжа > Продукти"). Categories may be user-defined in any language. Ignored for transfers or split
     * transactions; if null, classifies automatically from payee, note, and transaction history.
     * @param payeeName Optional payee or merchant name (e.g. "Starbucks"). Pending new payees are saved only when
     * the user confirms the draft in Financisto.
     * @param note Optional note or item description for the transaction.
     * @param isIncome True for income, false or null for expense. Ignored for transfers.
     * @param toAccountName Optional destination account name for transfers. Used when [toAccountId] is null.
     * Must be null when [splits] is non-empty.
     * @param transactionDateTime Optional transaction date and time. Defaults to EXIF or current date and time.
     * @param receiptImageUri Optional URI of a receipt photo to stage and attach to the transaction draft.
     * @param splits Optional list of receipt entries or category splits whose amounts sum to [amount]. Entries
     * resolving to the same category are gathered together, and collapse to a single category when all match one.
     * @param accountId Optional unique ID of an existing active source account from [AccountOption.id]. Takes
     * precedence over [accountName] and disambiguates duplicate or similar account names.
     * @param toAccountId Optional unique ID of an existing active destination account from [AccountOption.id] for
     * transfers. Takes precedence over [toAccountName]; must be null when [splits] is non-empty.
     * @return A [PendingIntent] that opens Financisto's pre-filled transaction review screen before saving.
     */
    @OptIn(ExperimentalUuidApi::class)
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    @AppFunctionBehaviorHints(
        isReadOnly = false,
        isDestructive = true,
        isIdempotent = false,
        isOpenWorld = false,
    )
    suspend fun openDraft(
        amount: Double,
        accountName: String? = null,
        categoryName: String? = null,
        payeeName: String? = null,
        note: String? = null,
        isIncome: Boolean? = null,
        toAccountName: String? = null,
        transactionDateTime: LocalDateTime? = null,
        receiptImageUri: Uri? = null,
        splits: List<TransactionSplitInput> = emptyList(),
        accountId: Long? = null,
        toAccountId: Long? = null,
    ): PendingIntent = executeOnIo("Failed to prepare transaction draft.") {
        val accounts = db.getAccounts()
        val catalog = ClassificationCatalog(db.getCategories(), db.getPayees(), db.getCategoryHistory())
        val (amountInCents, account) = validateAmountAndResolveAccount(
            amount = amount,
            accountName = accountName,
            accountId = accountId,
            accounts = accounts,
            allowNegative = !(isIncome == true && toAccountId == null && toAccountName.isNullOrBlank()),
        )
        val toAccount = resolveDestinationAccount(toAccountName, toAccountId, account, accounts, splits.isNotEmpty())
        val isIncomeTransaction = isIncome == true
        val resolvedCategory = resolveSingleCategory(
            categoryName = categoryName,
            catalog = catalog,
            payeeName = payeeName,
            note = note,
            account = account,
            isIncome = isIncomeTransaction,
            hasSplits = splits.isNotEmpty(),
            isTransfer = toAccount != null,
        )
        val resolvedSplits = resolveSplits(
            splits = splits,
            totalCents = amountInCents,
            catalog = catalog,
            payeeName = payeeName,
            isIncome = isIncomeTransaction,
        )
        val attachedPictureFileName = receiptImageUri?.let(db::saveReceiptPicture)
        val resolvedDateTime = transactionDateTime ?: receiptImageUri?.let(db::extractReceiptImageDateTime)
        val epochMillis = resolvedDateTime
            ?.atZone(ZoneId.systemDefault())
            ?.toInstant()
            ?.toEpochMilli()
            ?: clock.now().toEpochMilliseconds()
        val draft = buildAppFunctionDraft(
            draftId = Uuid.random().toString(),
            account = account,
            toAccount = toAccount,
            resolvedCategory = resolvedCategory,
            resolvedSplits = resolvedSplits,
            payee = resolvePayeeWithoutCreate(payeeName, catalog.payees),
            amountInCents = amountInCents,
            isIncome = isIncomeTransaction,
            note = note,
            attachment = DraftAttachment(
                dateTime = epochMillis,
                attachedPicture = attachedPictureFileName,
                receiptAttachFailed = receiptImageUri != null && attachedPictureFileName == null,
            ),
            splitCategoryId = SPLIT_CATEGORY_ID,
        )
        db.createTransactionReviewPendingIntent(draft)
    }

    private fun resolveCandidateAccount(
        accounts: List<AccountInfo>,
        accountQuery: String?,
    ): AccountInfo? {
        return when {
            !accountQuery.isNullOrBlank() ->
                CategoryClassifier.findBestMatches(accounts, accountQuery) { it.title }.singleOrNull()
            accounts.size == 1 -> accounts.first()
            else -> null
        }
    }

    private fun resolveReceiptCategories(
        catalog: ClassificationCatalog,
        lineItems: List<ReceiptLineItem>,
        categoryQuery: String?,
        merchantName: String?,
        receiptItems: String?,
        matchedAccount: AccountInfo?,
        isIncome: Boolean,
    ): ReceiptCategoryResolution {
        if (lineItems.isNotEmpty()) {
            val splitResult = CategoryClassifier.classifyLineItems(
                categories = catalog.categories,
                payees = catalog.payees,
                lineItems = lineItems,
                merchantName = merchantName,
                isIncome = isIncome,
                history = catalog.history,
            )
            return ReceiptCategoryResolution(
                isSplit = splitResult.isSplitTransaction,
                confidence = splitResult.overallConfidence,
                suggestedCategory = splitResult.overallCategory?.let {
                    CategoryOption(it.id, it.title, it.fullPath, it.isIncome)
                },
                suggestedSplits = splitResult.suggestedSplits,
            )
        }
        val singleResult = CategoryClassifier.classify(
            categories = catalog.categories,
            payees = catalog.payees,
            categoryQuery = categoryQuery,
            merchantName = merchantName,
            receiptItems = receiptItems,
            matchedAccount = matchedAccount,
            isIncome = isIncome,
            history = catalog.history,
        )
        return ReceiptCategoryResolution(
            isSplit = false,
            confidence = singleResult.confidence,
            suggestedCategory = singleResult.category?.let {
                CategoryOption(it.id, it.title, it.fullPath, it.isIncome)
            },
            suggestedSplits = emptyList(),
        )
    }

    private fun validateAmountAndResolveAccount(
        amount: Double,
        accountName: String?,
        accountId: Long?,
        accounts: List<AccountInfo>,
        allowNegative: Boolean,
    ): Pair<Long, AccountInfo> {
        val amountInCents = toValidatedMinorUnits(amount, "Transaction amount", allowNegative = allowNegative)
        return amountInCents to resolveUniqueAccount(accounts, accountId, accountName, "Account")
    }

    private fun resolveDestinationAccount(
        toAccountName: String?,
        toAccountId: Long?,
        sourceAccount: AccountInfo,
        accounts: List<AccountInfo>,
        hasSplits: Boolean,
    ): AccountInfo? {
        if (toAccountId == null && toAccountName.isNullOrBlank()) return null
        val toAccount = resolveUniqueAccount(accounts, toAccountId, toAccountName, "Destination account")
        val invalidReason = when {
            hasSplits ->
                "Cannot specify both destination account '${toAccountName ?: toAccount.title}' and category splits."
            toAccount.id == sourceAccount.id ->
                "Source and destination accounts must be different ('${sourceAccount.title}')."
            else -> null
        }
        if (invalidReason != null) {
            throw AppFunctionInvalidArgumentException(invalidReason)
        }
        return toAccount
    }

    private fun resolveSingleCategory(
        categoryName: String?,
        catalog: ClassificationCatalog,
        payeeName: String?,
        note: String?,
        account: AccountInfo,
        isIncome: Boolean,
        hasSplits: Boolean,
        isTransfer: Boolean,
    ): CategoryInfo? {
        if (hasSplits || isTransfer) return null
        return if (!categoryName.isNullOrBlank()) {
            CategoryClassifier.findCategoryMatch(catalog.categories, categoryName, isIncome)
                ?: throw AppFunctionElementNotFoundException(
                    "Category '$categoryName' not found. Available categories: " +
                        "${catalog.categories.joinToString(", ") { it.fullPath }.ifEmpty { "none" }}."
                )
        } else {
            CategoryClassifier.classify(
                categories = catalog.categories,
                payees = catalog.payees,
                categoryQuery = null,
                merchantName = payeeName,
                receiptItems = note,
                matchedAccount = account,
                isIncome = isIncome,
                history = catalog.history,
            ).category
        }
    }

    private fun resolveSplits(
        splits: List<TransactionSplitInput>,
        totalCents: Long,
        catalog: ClassificationCatalog,
        payeeName: String?,
        isIncome: Boolean,
    ): List<TransactionSplit> {
        if (splits.isEmpty()) return emptyList()
        val adjustedCentsList = validateSplitAmounts(splits, totalCents)
        val signMultiplier = if (isIncome) 1L else -1L
        val availableCategories = catalog.categories.joinToString(", ") { it.fullPath }.ifEmpty { "none" }

        val resolvedEntries = splits.mapIndexed { index, split ->
            val resolvedCategory = if (!split.categoryName.isNullOrBlank()) {
                CategoryClassifier.findCategoryMatch(catalog.categories, split.categoryName, isIncome)
            } else {
                CategoryClassifier.classify(
                    categories = catalog.categories,
                    payees = catalog.payees,
                    categoryQuery = null,
                    merchantName = payeeName,
                    receiptItems = split.note,
                    matchedAccount = null,
                    isIncome = isIncome,
                    history = catalog.history,
                    allowMerchantAndAccountFallback = false,
                ).category
            } ?: throw AppFunctionElementNotFoundException(
                "Split category '${split.categoryName ?: split.note.orEmpty()}' not found. " +
                    "Available categories: $availableCategories."
            )
            TransactionSplit(
                categoryId = resolvedCategory.id,
                amount = signMultiplier * adjustedCentsList[index],
                note = split.note.orEmpty(),
            )
        }
        return groupSplitsByCategory(resolvedEntries)
    }

    private fun validateSplitAmounts(splits: List<TransactionSplitInput>, totalCents: Long): List<Long> {
        val rawCents = splits.mapIndexed { index, split ->
            toValidatedMinorUnits(split.amount, "Split #${index + 1} amount", allowNegative = false)
        }
        val sumSplitCents = rawCents.sum()
        val remainder = totalCents - sumSplitCents
        if (abs(remainder) > 1L) {
            throw AppFunctionInvalidArgumentException(
                "Sum of split amounts (${sumSplitCents / AmountPrecision.CENTS_PER_UNIT}) does not equal " +
                    "total transaction amount (${totalCents / AmountPrecision.CENTS_PER_UNIT})."
            )
        }
        if (remainder == 0L) return rawCents
        val adjustedIndex = rawCents.indices.lastOrNull { rawCents[it] + remainder > 0L }
            ?: throw AppFunctionInvalidArgumentException(
                "Sum of split amounts (${sumSplitCents / AmountPrecision.CENTS_PER_UNIT}) does not equal " +
                    "total transaction amount (${totalCents / AmountPrecision.CENTS_PER_UNIT})."
            )
        return rawCents.mapIndexed { index, cents ->
            if (index == adjustedIndex) cents + remainder else cents
        }
    }

    private fun resolvePayeeWithoutCreate(
        payeeName: String?,
        payees: List<PayeeInfo>,
    ): Pair<Long?, String?> {
        if (payeeName.isNullOrBlank()) return null to null
        val trimmed = payeeName.trim()
        val existing = CategoryClassifier.findBestMatch(payees, trimmed) { it.title }
        return if (existing != null) {
            existing.id to existing.title
        } else {
            null to trimmed
        }
    }

    private companion object {
        private const val SPLIT_CATEGORY_ID = -1L
    }
}

private data class ClassificationCatalog(
    val categories: List<CategoryInfo>,
    val payees: List<PayeeInfo>,
    val history: List<HistoricalCategorySignal>,
)

private data class ReceiptCategoryResolution(
    val isSplit: Boolean,
    val confidence: CategoryMatchConfidence,
    val suggestedCategory: CategoryOption?,
    val suggestedSplits: List<SuggestedSplit>,
)

/** Summary of an active Financisto account. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class AccountOption(
    /** Unique database identifier of the account. */
    val id: Long,
    /** Display name of the account (e.g. "Cash", "Main Card"). */
    val name: String,
    /** ISO currency code of the account (e.g. "USD", "EUR"). */
    val currency: String,
    /** Account type identifier (e.g. "CASH", "CARD", "BANK"). */
    val type: String,
)

/** Summary of an existing Financisto transaction category. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CategoryOption(
    /** Unique database identifier of the category. */
    val id: Long,
    /** Display name of the category (e.g. "Groceries"). */
    val name: String,
    /** Full hierarchical category path (e.g. "Food > Groceries"). */
    val fullPath: String,
    /** True if this is an income category, false if it is an expense category. */
    val isIncome: Boolean,
)

/** An individual entry extracted from a receipt for category classification and grouping. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ReceiptLineItem(
    /** Description of the purchased item or entry (e.g. "Milk and bread", "Birthday gift"). */
    val description: String,
    /** Optional positive amount with at most 2 decimal places for this item or entry (e.g. 25.00). */
    val amount: Double? = null,
    /**
     * Optional category name or path hint in the user's category language (e.g. "Groceries", "Продукти", "Gifts").
     * Categories may be user-defined in any language; map receipt items semantically to `candidateCategories`
     * returned by `prepareReceiptTransaction`.
     */
    val categoryQuery: String? = null,
    /**
     * Optional semantic category hint in the user's category language (e.g. "Groceries", "Продукти", "Gifts").
     * Categories may be user-defined in any language; map receipt items semantically to `candidateCategories`
     * returned by `prepareReceiptTransaction`.
     */
    val categoryHint: String? = null,
)

/** A category group or unmatched receipt entry returned for split detection. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class SuggestedSplit(
    /** The matched existing category for this group, or null if unmatched and needing semantic mapping. */
    val category: CategoryOption?,
    /** Confidence level of this entry's category match: "HIGH", "MEDIUM", "LOW", or "NONE". */
    val categoryConfidence: String,
    /** Total amount summed for this category group, or null if item amounts were not provided. */
    val amount: Double?,
    /** Combined description of the receipt entries in this group. */
    val note: String,
)

/** Input for a receipt entry or category split when preparing a transaction draft. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class TransactionSplitInput(
    /** Positive amount with at most 2 decimal places allocated to this entry or split (must be at least 0.01). */
    val amount: Double,
    /** Existing category name or full path for this entry (e.g. "Food > Groceries", "Gifts"). */
    val categoryName: String? = null,
    /** Optional note or item description for this entry. */
    val note: String? = null,
)

/** Result of classifying receipt details against existing categories and resolving candidate accounts. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ReceiptTransactionPreparation(
    /** The resolved account when accountQuery uniquely matches or only one active account exists; null otherwise. */
    val matchedAccount: AccountOption?,
    /** Active accounts available to record the transaction. */
    val candidateAccounts: List<AccountOption>,
    /** Best-matching existing category only when all receipt entries fall into one category, or null otherwise. */
    val suggestedCategory: CategoryOption?,
    /** Overall confidence level of the category classification: "HIGH", "MEDIUM", "LOW", or "NONE". */
    val categoryConfidence: String,
    /** True when lineItems match two or more distinct existing categories in the same checkout. */
    val isSplitTransaction: Boolean,
    /** Gathered category groups and any unmatched entries when lineItems are provided. */
    val suggestedSplits: List<SuggestedSplit>,
    /** Existing categories matching the transaction type (expense or income). */
    val candidateCategories: List<CategoryOption>,
    /** Existing payee name if merchantName matched a known payee, or the provided merchantName. */
    val resolvedPayeeName: String?,
    /** Transaction date and time resolved from receiptDateTime or the receipt image EXIF metadata. */
    val resolvedDateTime: LocalDateTime?,
    /** True when multiple accounts match or no account was specified and the user must choose an account. */
    val requiresAccountSelection: Boolean,
    /** True when categoryConfidence is "LOW" or "NONE" or when isSplitTransaction is true. */
    val requiresCategoryConfirmation: Boolean,
)

private data class DraftAttachment(
    val dateTime: Long,
    val attachedPicture: String?,
    val receiptAttachFailed: Boolean,
)

private fun buildAppFunctionDraft(
    draftId: String,
    account: AccountInfo,
    toAccount: AccountInfo?,
    resolvedCategory: CategoryInfo?,
    resolvedSplits: List<TransactionSplit>,
    payee: Pair<Long?, String?>,
    amountInCents: Long,
    isIncome: Boolean,
    note: String?,
    attachment: DraftAttachment,
    splitCategoryId: Long,
): AppFunctionTransactionDraft {
    val isExpenseOrTransfer = toAccount != null || !isIncome
    val signMultiplier = if (isExpenseOrTransfer) -1L else 1L
    val isSplit = resolvedSplits.size >= 2
    val collapsedSingleSplit = resolvedSplits.singleOrNull()
    return AppFunctionTransactionDraft(
        draftId = draftId,
        fromAccountId = account.id,
        toAccountId = toAccount?.id,
        categoryId = when {
            isSplit -> splitCategoryId
            collapsedSingleSplit != null -> collapsedSingleSplit.categoryId
            else -> resolvedCategory?.id ?: 0L
        },
        payeeId = payee.first,
        payeeName = payee.second,
        amount = signMultiplier * amountInCents,
        toAmount = toAccount?.takeIf { isSameCurrency(account, it) }?.let { amountInCents },
        isIncome = toAccount == null && isIncome,
        note = resolveCollapsedNote(note, collapsedSingleSplit),
        dateTime = attachment.dateTime,
        attachedPicture = attachment.attachedPicture,
        splits = if (isSplit) resolvedSplits else emptyList(),
        receiptAttachFailed = attachment.receiptAttachFailed,
    )
}

private fun resolveCollapsedNote(parentNote: String?, collapsedSingleSplit: TransactionSplit?): String {
    if (collapsedSingleSplit == null) return parentNote.orEmpty()
    val trimmedParent = parentNote?.trim().orEmpty()
    val trimmedSplit = collapsedSingleSplit.note.trim()
    return when {
        trimmedParent.isEmpty() -> trimmedSplit
        trimmedSplit.isEmpty() || trimmedParent.equals(trimmedSplit, ignoreCase = true) -> trimmedParent
        else -> "$trimmedParent: $trimmedSplit"
    }
}

private fun groupSplitsByCategory(splits: List<TransactionSplit>): List<TransactionSplit> {
    val grouped = LinkedHashMap<Long, MutableList<Pair<Long, String>>>()
    for (split in splits) {
        grouped.getOrPut(split.categoryId) { mutableListOf() }.add(split.amount to split.note)
    }
    return grouped.map { (categoryId, entries) ->
        val summedAmount = entries.sumOf { it.first }
        val combinedNote = entries
            .map { it.second.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(", ")
        TransactionSplit(
            categoryId = categoryId,
            amount = summedAmount,
            note = combinedNote,
        )
    }
}

// Map exceptions outside withContext so AppFunctionException never crosses a dispatcher boundary
// under JVM stack-trace recovery (kotlinx-coroutines calls getMethod, linking absent extension types).
@Suppress("InjectDispatcher")
private suspend fun <T> executeOnIo(
    fallbackMessage: String,
    block: () -> T,
): T {
    val outcome = withContext(Dispatchers.IO) {
        runCatching(block).onFailure { error ->
            if (error is CancellationException) throw error
        }
    }
    return outcome.getOrElse { error ->
        throw (error as? AppFunctionException)
            ?: AppFunctionAppUnknownException(error.message ?: fallbackMessage)
    }
}

private fun resolveUniqueAccount(
    accounts: List<AccountInfo>,
    accountId: Long?,
    accountName: String?,
    roleLabel: String,
): AccountInfo {
    val available = accounts.joinToString(", ") { it.title }.ifEmpty { "none" }
    val byId = if (accountId != null) {
        if (accountId <= 0L) {
            throw AppFunctionInvalidArgumentException("$roleLabel ID must be a positive identifier.")
        }
        accounts.firstOrNull { it.id == accountId } ?: throw AppFunctionElementNotFoundException(
            "$roleLabel ID $accountId not found. Available accounts: $available."
        )
    } else {
        null
    }
    return byId ?: resolveUniqueAccountByName(accounts, accountName, roleLabel, available)
}

private fun resolveUniqueAccountByName(
    accounts: List<AccountInfo>,
    accountName: String?,
    roleLabel: String,
    available: String,
): AccountInfo {
    val query = accountName?.takeIf { it.isNotBlank() }
    if (query == null && accounts.size == 1) return accounts.single()
    val matches = if (query != null) {
        CategoryClassifier.findBestMatches(accounts, query) { it.title }
    } else {
        emptyList()
    }
    val invalidReason = when {
        query == null -> "$roleLabel name or ID is required. Available accounts: $available."
        matches.size > 1 ->
            "$roleLabel '$query' matches multiple accounts: " +
                "${matches.joinToString(", ") { "${it.title} (id=${it.id})" }}. " +
                "Available accounts: $available."
        else -> null
    }
    if (invalidReason != null) {
        throw AppFunctionInvalidArgumentException(invalidReason)
    }
    return matches.singleOrNull() ?: throw AppFunctionElementNotFoundException(
        "$roleLabel '$query' not found. Available accounts: $available."
    )
}

private object AmountPrecision {
    const val CENTS_PER_UNIT = 100.0
    const val EPSILON = 1e-4
    const val MAX_STORED_CENTS = 1e14
}

private fun isSameCurrency(from: AccountInfo, to: AccountInfo): Boolean {
    return when {
        from.currencyId > 0L && to.currencyId > 0L -> from.currencyId == to.currencyId
        from.currencyCode.isNotBlank() && to.currencyCode.isNotBlank() ->
            from.currencyCode.equals(to.currencyCode, ignoreCase = true)
        else -> false
    }
}

private fun toValidatedMinorUnits(
    amount: Double,
    label: String,
    allowNegative: Boolean,
): Long {
    val scaled = if (amount.isFinite()) abs(amount) * AmountPrecision.CENTS_PER_UNIT else 0.0
    val rounded = round(scaled)
    val cents = rounded.toLong()
    val invalidReason = when {
        !amount.isFinite() -> "$label must be a finite number."
        !allowNegative && amount <= 0.0 -> "$label must be greater than 0.0."
        scaled > AmountPrecision.MAX_STORED_CENTS -> "$label exceeds the maximum supported amount."
        abs(scaled - rounded) > AmountPrecision.EPSILON ->
            "$label ($amount) supports at most 2 decimal places for stored amounts."
        cents <= 0L -> "$label must be at least 0.01."
        else -> null
    }
    if (invalidReason != null) {
        throw AppFunctionInvalidArgumentException(invalidReason)
    }
    return cents
}
