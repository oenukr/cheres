// SPDX-License-Identifier: GPL-2.0-only
@file:JvmName("AccountUiMapper")

package ru.orangesoftware.financisto.model

import android.content.Context
import android.content.res.Resources

sealed interface AccountSubtypeUiState {
    data object None : AccountSubtypeUiState

    data class Card(val issuer: CardIssuer) : AccountSubtypeUiState

    data class Electronic(val paymentType: ElectronicPaymentType) : AccountSubtypeUiState
}

data class AccountUiState(
    val accountType: AccountType,
    val subtype: AccountSubtypeUiState,
    val iconResId: Int,
    val typeLabel: String,
    val subtypeLabel: String?,
)

fun Account.resolvedAccountType(): AccountType = AccountType.fromCode(type)

fun Account.assignAccountType(value: AccountType) {
    type = value.dbCode
}

fun Account.resolvedCardIssuer(): CardIssuer = CardIssuer.fromCode(cardIssuer)

fun Account.assignCardIssuer(value: CardIssuer) {
    cardIssuer = value.dbCode
}

fun Account.resolvedElectronicPaymentType(): ElectronicPaymentType {
    if (type?.trim() == ElectronicPaymentType.PAYPAL.dbCode &&
        ElectronicPaymentType.fromCodeOrNull(cardIssuer) == null
    ) {
        return ElectronicPaymentType.PAYPAL
    }
    return ElectronicPaymentType.fromCode(cardIssuer)
}

fun Account.assignElectronicPaymentType(value: ElectronicPaymentType) {
    cardIssuer = value.dbCode
}

fun Account.resolveTypeLabel(context: Context): String {
    val resolved = resolvedAccountType()
    return resolveEnumLabel(context, resolved.titleId, resolved.dbCode)
}

fun Account.toUiState(context: Context): AccountUiState {
    val accountType = resolvedAccountType()
    val subtype = when {
        accountType.isCard -> AccountSubtypeUiState.Card(resolvedCardIssuer())
        accountType.isElectronic -> AccountSubtypeUiState.Electronic(resolvedElectronicPaymentType())
        else -> AccountSubtypeUiState.None
    }
    val iconResId = when (subtype) {
        is AccountSubtypeUiState.Card -> subtype.issuer.iconId
        is AccountSubtypeUiState.Electronic -> subtype.paymentType.iconId
        AccountSubtypeUiState.None -> accountType.iconId
    }
    val typeLabel = resolveEnumLabel(context, accountType.titleId, accountType.dbCode)
    val subtypeLabel = when (subtype) {
        is AccountSubtypeUiState.Card ->
            resolveEnumLabel(context, subtype.issuer.titleId, subtype.issuer.dbCode)
        is AccountSubtypeUiState.Electronic ->
            resolveEnumLabel(context, subtype.paymentType.titleId, subtype.paymentType.dbCode)
        AccountSubtypeUiState.None -> null
    }
    return AccountUiState(
        accountType = accountType,
        subtype = subtype,
        iconResId = iconResId,
        typeLabel = typeLabel,
        subtypeLabel = subtypeLabel,
    )
}

private fun resolveEnumLabel(context: Context, resId: Int, fallback: String): String {
    val resolved: String? = try {
        context.getString(resId)
    } catch (_: Resources.NotFoundException) {
        null
    }
    return resolved?.takeIf { it.isNotBlank() } ?: fallback
}
